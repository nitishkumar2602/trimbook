package com.trimbook.service;

import com.trimbook.dto.BookingDtos.*;
import com.trimbook.dto.PaymentDtos.*;
import com.trimbook.entity.*;
import com.trimbook.exception.ApiException;
import com.trimbook.exception.ResourceNotFoundException;
import com.trimbook.exception.SlotUnavailableException;
import com.trimbook.repository.*;
import com.trimbook.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;
    private final BarberRepository barberRepository;
    private final SalonServiceItemRepository serviceRepository;
    private final BarberAvailabilityRepository availabilityRepository;
    private final UserRepository userRepository;
    private final PaymentRepository paymentRepository;
    private final CancellationRefundRepository refundRepository;
    private final PaymentGatewayService paymentGatewayService;
    private final CancellationPolicyService cancellationPolicyService;
    private final EmailNotificationService emailNotificationService;

    @Value("${app.booking.hold-minutes:5}")
    private int holdMinutes;

    @Value("${app.upi.merchant-id:trimbook@upi}")
    private String merchantUpiId;

    @Value("${app.upi.merchant-name:TrimBook Salon}")
    private String merchantName;

    @Transactional
    public BookingResponse createBooking(UserPrincipal principal, CreateBookingRequest req) {
        LocalDateTime now = LocalDateTime.now();
        if (!req.startTime().isAfter(now)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Appointment start time must be in the future");
        }

        // Pessimistic row lock serializes concurrent bookings for the same barber
        Barber barber = barberRepository.findByIdForUpdate(req.barberId())
                .orElseThrow(() -> new ResourceNotFoundException("Barber not found"));
        if (!Boolean.TRUE.equals(barber.getActive())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Selected barber is currently unavailable");
        }

        SalonServiceItem service = serviceRepository.findById(req.serviceId())
                .orElseThrow(() -> new ResourceNotFoundException("Service not found"));
        if (!Boolean.TRUE.equals(service.getActive())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Selected service is currently unavailable");
        }

        LocalDateTime start = req.startTime();
        LocalDateTime end = start.plusMinutes(service.getDurationMinutes());

        BarberAvailability availability = availabilityRepository
                .findByBarberIdAndDayOfWeek(barber.getId(), start.getDayOfWeek())
                .orElseThrow(() -> new SlotUnavailableException("Barber does not work on " + start.getDayOfWeek()));

        if (Boolean.TRUE.equals(availability.getDayOff())
                || start.toLocalTime().isBefore(availability.getStartTime())
                || end.toLocalTime().isAfter(availability.getEndTime())
                || !start.toLocalDate().equals(end.toLocalDate())) {
            throw new SlotUnavailableException("Selected time is outside barber working hours");
        }

        List<Booking> overlaps = bookingRepository.findOverlappingBookings(
                barber.getId(), SlotService.BLOCKING_STATUSES, start, end);

        boolean conflict = overlaps.stream().anyMatch(b -> {
            if (b.getStatus() == BookingStatus.PENDING_PAYMENT
                    && b.getHoldExpiresAt() != null
                    && !b.getHoldExpiresAt().isAfter(now)) {
                b.setStatus(BookingStatus.EXPIRED);
                bookingRepository.save(b);
                return false;
            }
            return true;
        });

        if (conflict) {
            throw new SlotUnavailableException("This slot was just taken. Please pick another time.");
        }

        User customer = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Booking booking = Booking.builder()
                .customer(customer)
                .barber(barber)
                .service(service)
                .startTime(start)
                .endTime(end)
                .status(BookingStatus.PENDING_PAYMENT)
                .holdExpiresAt(now.plusMinutes(holdMinutes))
                .totalAmount(service.getPrice())
                .haircutStyle(req.haircutStyle() != null && !req.haircutStyle().isBlank() ? req.haircutStyle().trim() : null)
                .notes(req.notes())
                .build();

        booking = bookingRepository.save(booking);
        return toResponse(booking);
    }

    @Transactional
    public CreateOrderResponse createPaymentOrder(UserPrincipal principal, Long bookingId) {
        Booking booking = bookingRepository.findByIdWithDetails(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        ensureOwnerOrAdmin(principal, booking);

        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
            throw new ApiException(HttpStatus.CONFLICT, "Booking is not awaiting payment (status: " + booking.getStatus() + ")");
        }
        if (booking.getHoldExpiresAt() != null && !booking.getHoldExpiresAt().isAfter(LocalDateTime.now())) {
            booking.setStatus(BookingStatus.EXPIRED);
            bookingRepository.save(booking);
            throw new ApiException(HttpStatus.CONFLICT, "Your slot hold has expired. Please book again.");
        }

        Payment payment = paymentRepository.findByBookingId(bookingId).orElseGet(() -> {
            String orderId = paymentGatewayService.createOrder(booking.getId(), booking.getTotalAmount(), "INR");
            Payment p = Payment.builder()
                    .booking(booking)
                    .gatewayOrderId(orderId)
                    .amount(booking.getTotalAmount())
                    .currency("INR")
                    .status(PaymentStatus.CREATED)
                    .signatureVerified(false)
                    .build();
            return paymentRepository.save(p);
        });

        long paise = payment.getAmount().multiply(BigDecimal.valueOf(100)).longValueExact();
        String upiQrPayload = buildUpiPayload(payment.getGatewayOrderId(), payment.getAmount(), booking.getId());
        return new CreateOrderResponse(
                booking.getId(),
                payment.getGatewayOrderId(),
                payment.getAmount(),
                paise,
                payment.getCurrency(),
                paymentGatewayService.getPublicKeyId(),
                paymentGatewayService.isMockMode(),
                merchantUpiId,
                merchantName,
                upiQrPayload,
                paymentGatewayService.isMockMode() ? "Use /api/payments/mock-checkout to simulate Razorpay payment." : null
        );
    }

    @Transactional
    public MockCheckoutResponse simulateMockCheckout(UserPrincipal principal, Long bookingId) {
        if (!paymentGatewayService.isMockMode()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Mock checkout is disabled in production mode");
        }
        Booking booking = bookingRepository.findByIdWithDetails(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        ensureOwnerOrAdmin(principal, booking);

        Payment payment = paymentRepository.findByBookingId(bookingId)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Create a payment order first"));

        String fakePaymentId = "pay_mock_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);
        String signature = paymentGatewayService.computeSignature(payment.getGatewayOrderId(), fakePaymentId);
        return new MockCheckoutResponse(bookingId, payment.getGatewayOrderId(), fakePaymentId, signature);
    }

    @Transactional
    public VerifyPaymentResponse verifyPayment(UserPrincipal principal, VerifyPaymentRequest req) {
        Booking booking = bookingRepository.findByIdWithDetails(req.bookingId())
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        ensureOwnerOrAdmin(principal, booking);

        Payment payment = paymentRepository.findByBookingId(booking.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Payment order not found for booking"));

        if (!payment.getGatewayOrderId().equals(req.gatewayOrderId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Payment order ID mismatch");
        }

        // Idempotency: repeated verification for an already paid booking returns success cleanly
        if (payment.getStatus() == PaymentStatus.PAID && booking.getStatus() == BookingStatus.CONFIRMED) {
            return new VerifyPaymentResponse(
                    booking.getId(), payment.getGatewayOrderId(), payment.getGatewayPaymentId(),
                    payment.getStatus(), booking.getStatus().name(), true, "Payment already verified"
            );
        }

        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
            throw new ApiException(HttpStatus.CONFLICT, "Cannot verify payment for booking in status " + booking.getStatus());
        }

        if (booking.getHoldExpiresAt() != null && !booking.getHoldExpiresAt().isAfter(LocalDateTime.now())) {
            booking.setStatus(BookingStatus.EXPIRED);
            payment.setStatus(PaymentStatus.FAILED);
            bookingRepository.save(booking);
            paymentRepository.save(payment);
            throw new ApiException(HttpStatus.CONFLICT, "Slot hold expired before payment completed");
        }

        boolean valid = paymentGatewayService.verifyPaymentSignature(
                req.gatewayOrderId(), req.gatewayPaymentId(), req.signature());

        if (!valid) {
            payment.setStatus(PaymentStatus.FAILED);
            paymentRepository.save(payment);
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid payment signature");
        }

        payment.setGatewayPaymentId(req.gatewayPaymentId());
        payment.setStatus(PaymentStatus.PAID);
        payment.setPaymentMethod(req.paymentMethod() != null && !req.paymentMethod().isBlank()
                ? req.paymentMethod().trim().toUpperCase()
                : "UPI");
        payment.setSignatureVerified(true);
        paymentRepository.save(payment);

        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setHoldExpiresAt(null);
        bookingRepository.save(booking);

        emailNotificationService.sendBookingConfirmation(booking, req.gatewayPaymentId(), payment.getPaymentMethod());

        return new VerifyPaymentResponse(
                booking.getId(), payment.getGatewayOrderId(), payment.getGatewayPaymentId(),
                payment.getStatus(), booking.getStatus().name(), true, "Payment verified and booking confirmed!"
        );
    }

    public RefundPreviewResponse previewCancellation(UserPrincipal principal, Long bookingId) {
        Booking booking = bookingRepository.findByIdWithDetails(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        ensureCanViewOrCancel(principal, booking);

        if (booking.getStatus() == BookingStatus.PENDING_PAYMENT) {
            return new RefundPreviewResponse(bookingId, 0, BigDecimal.ZERO,
                    "No payment captured yet. Cancelling releases your held slot immediately with no charge.");
        }
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new ApiException(HttpStatus.CONFLICT, "Only pending or confirmed bookings can be cancelled");
        }

        CancellationPolicyService.RefundCalculation calc = cancellationPolicyService.calculate(
                booking.getStartTime(), booking.getTotalAmount(), LocalDateTime.now());
        return new RefundPreviewResponse(bookingId, calc.percentage(), calc.amount(), calc.description());
    }

    @Transactional
    public BookingResponse cancelBooking(UserPrincipal principal, Long bookingId, CancelBookingRequest req) {
        Booking booking = bookingRepository.findByIdWithDetails(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        ensureCanViewOrCancel(principal, booking);

        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT && booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new ApiException(HttpStatus.CONFLICT, "Booking cannot be cancelled in status " + booking.getStatus());
        }

        LocalDateTime now = LocalDateTime.now();
        User actor = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Payment payment = paymentRepository.findByBookingId(bookingId).orElse(null);
        boolean wasPaid = payment != null && payment.getStatus() == PaymentStatus.PAID;

        int refundPct = 0;
        BigDecimal refundAmount = BigDecimal.ZERO;
        String gatewayRefundId = null;
        RefundStatus refundStatus = RefundStatus.NOT_APPLICABLE;

        if (wasPaid) {
            CancellationPolicyService.RefundCalculation calc = cancellationPolicyService.calculate(
                    booking.getStartTime(), booking.getTotalAmount(), now);
            refundPct = calc.percentage();
            refundAmount = calc.amount();

            if (refundAmount.compareTo(BigDecimal.ZERO) > 0) {
                gatewayRefundId = paymentGatewayService.initiateRefund(payment.getGatewayPaymentId(), refundAmount);
                refundStatus = RefundStatus.PROCESSED;
                payment.setStatus(refundPct == 100 ? PaymentStatus.REFUNDED : PaymentStatus.PARTIALLY_REFUNDED);
                paymentRepository.save(payment);
            }
        }

        booking.setStatus(BookingStatus.CANCELLED);
        booking.setHoldExpiresAt(null);
        bookingRepository.save(booking);

        CancellationRefund refund = CancellationRefund.builder()
                .booking(booking)
                .cancelledBy(actor)
                .reason(req != null ? req.reason() : null)
                .cancelledAt(now)
                .refundPercentage(refundPct)
                .refundAmount(refundAmount)
                .gatewayRefundId(gatewayRefundId)
                .refundStatus(refundStatus)
                .build();
        refundRepository.save(refund);

        emailNotificationService.sendCancellationNotification(booking, refund);

        return toResponse(booking);
    }

    public List<BookingResponse> getMyBookings(UserPrincipal principal) {
        return bookingRepository.findByCustomerIdWithDetails(principal.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    public BookingResponse getBookingById(UserPrincipal principal, Long bookingId) {
        Booking booking = bookingRepository.findByIdWithDetails(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        ensureCanViewOrCancel(principal, booking);
        return toResponse(booking);
    }

    public List<BookingResponse> getBarberSchedule(UserPrincipal principal, LocalDateTime from, LocalDateTime to) {
        Barber barber = barberRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "No barber profile linked to this account"));
        return bookingRepository.findByBarberIdAndRange(barber.getId(), from, to).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public BookingResponse updateBookingStatus(UserPrincipal principal, Long bookingId, BookingStatus nextStatus) {
        Booking booking = bookingRepository.findByIdWithDetails(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        boolean isAdmin = principal.getRole() == Role.ADMIN;
        boolean isAssignedBarber = booking.getBarber().getUser().getId().equals(principal.getId());
        if (!isAdmin && !isAssignedBarber) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the assigned barber or admin can update this status");
        }

        if (nextStatus != BookingStatus.COMPLETED && nextStatus != BookingStatus.NO_SHOW) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Barbers can only mark bookings COMPLETED or NO_SHOW");
        }
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new ApiException(HttpStatus.CONFLICT, "Only CONFIRMED bookings can be updated to " + nextStatus);
        }

        booking.setStatus(nextStatus);
        return toResponse(bookingRepository.save(booking));
    }

    public List<BookingResponse> getAllBookings() {
        return bookingRepository.findAllWithDetails().stream()
                .map(this::toResponse)
                .toList();
    }

    public BookingResponse toResponse(Booking b) {
        PaymentSummary paymentSummary = paymentRepository.findByBookingId(b.getId())
                .map(p -> new PaymentSummary(p.getGatewayOrderId(), p.getGatewayPaymentId(),
                        p.getAmount(), p.getCurrency(), p.getStatus(), p.getPaymentMethod(), p.getSignatureVerified()))
                .orElse(null);

        RefundSummary refundSummary = refundRepository.findByBookingId(b.getId())
                .map(r -> new RefundSummary(r.getReason(), r.getCancelledAt(), r.getRefundPercentage(),
                        r.getRefundAmount(), r.getGatewayRefundId(), r.getRefundStatus()))
                .orElse(null);

        return new BookingResponse(
                b.getId(),
                b.getCustomer().getId(),
                b.getCustomer().getName(),
                b.getCustomer().getEmail(),
                b.getBarber().getId(),
                b.getBarber().getUser().getName(),
                b.getService().getId(),
                b.getService().getName(),
                b.getService().getDurationMinutes(),
                b.getStartTime(),
                b.getEndTime(),
                b.getStatus(),
                b.getHoldExpiresAt(),
                b.getTotalAmount(),
                b.getHaircutStyle(),
                b.getNotes(),
                paymentSummary,
                refundSummary,
                b.getCreatedAt()
        );
    }

    private String buildUpiPayload(String orderId, BigDecimal amount, Long bookingId) {
        String encName = java.net.URLEncoder.encode(merchantName, java.nio.charset.StandardCharsets.UTF_8)
                .replace("+", "%20");
        String encNote = java.net.URLEncoder.encode("TrimBook Booking #" + bookingId, java.nio.charset.StandardCharsets.UTF_8)
                .replace("+", "%20");
        return String.format(
                "upi://pay?pa=%s&pn=%s&am=%s&cu=INR&tr=%s&tn=%s",
                merchantUpiId,
                encName,
                amount.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString(),
                orderId,
                encNote
        );
    }

    private void ensureOwnerOrAdmin(UserPrincipal principal, Booking booking) {
        if (principal.getRole() != Role.ADMIN && !booking.getCustomer().getId().equals(principal.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You do not own this booking");
        }
    }

    private void ensureCanViewOrCancel(UserPrincipal principal, Booking booking) {
        boolean isOwner = booking.getCustomer().getId().equals(principal.getId());
        boolean isBarber = booking.getBarber().getUser().getId().equals(principal.getId());
        boolean isAdmin = principal.getRole() == Role.ADMIN;
        if (!isOwner && !isBarber && !isAdmin) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You do not have access to this booking");
        }
    }
}
