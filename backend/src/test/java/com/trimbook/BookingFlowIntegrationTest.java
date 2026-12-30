package com.trimbook;

import com.trimbook.dto.BookingDtos.*;
import com.trimbook.dto.PaymentDtos.*;
import com.trimbook.entity.Barber;
import com.trimbook.entity.BookingStatus;
import com.trimbook.entity.PaymentStatus;
import com.trimbook.entity.RefundStatus;
import com.trimbook.entity.SalonServiceItem;
import com.trimbook.entity.User;
import com.trimbook.exception.ApiException;
import com.trimbook.exception.SlotUnavailableException;
import com.trimbook.repository.BarberAvailabilityRepository;
import com.trimbook.repository.BarberRepository;
import com.trimbook.repository.SalonServiceItemRepository;
import com.trimbook.repository.UserRepository;
import com.trimbook.security.UserPrincipal;
import com.trimbook.service.BookingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class BookingFlowIntegrationTest {

    @Autowired private BookingService bookingService;
    @Autowired private UserRepository userRepository;
    @Autowired private BarberRepository barberRepository;
    @Autowired private SalonServiceItemRepository serviceRepository;
    @Autowired private BarberAvailabilityRepository availabilityRepository;

    private LocalDateTime nextOpenSlot(Barber barber) {
        LocalDate date = LocalDate.now().plusDays(2);
        for (int i = 0; i < 7; i++) {
            LocalDate candidate = date.plusDays(i);
            var avail = availabilityRepository.findByBarberIdAndDayOfWeek(barber.getId(), candidate.getDayOfWeek());
            if (avail.isPresent() && !Boolean.TRUE.equals(avail.get().getDayOff())) {
                return LocalDateTime.of(candidate, LocalTime.of(11, 0));
            }
        }
        throw new IllegalStateException("No open day found for barber");
    }

    @Test
    void fullBookPayVerifyCancelAndRebookFlow() {
        User customer = userRepository.findByEmailIgnoreCase("customer@trimbook.com").orElseThrow();
        UserPrincipal principal = new UserPrincipal(customer);
        Barber barber = barberRepository.findByActiveTrueOrderByRatingDesc().get(0);
        SalonServiceItem service = serviceRepository.findByNameIgnoreCase("Signature Haircut").orElseThrow();
        LocalDateTime slot = nextOpenSlot(barber);

        // 1. Create booking (holds slot)
        BookingResponse created = bookingService.createBooking(
                principal, new CreateBookingRequest(barber.getId(), service.getId(), slot, "Mid Skin Fade", "Short on sides"));
        assertEquals(BookingStatus.PENDING_PAYMENT, created.status());
        assertEquals("Mid Skin Fade", created.haircutStyle());
        assertNotNull(created.holdExpiresAt());

        // 2. Concurrent / duplicate booking for same overlapping slot must return 409 conflict
        assertThrows(SlotUnavailableException.class, () -> bookingService.createBooking(
                principal, new CreateBookingRequest(barber.getId(), service.getId(), slot, "Classic Taper", "Double book attempt")));

        // 3. Overlapping start time (15 min later) must also be blocked
        assertThrows(SlotUnavailableException.class, () -> bookingService.createBooking(
                principal, new CreateBookingRequest(barber.getId(), service.getId(), slot.plusMinutes(15), "Buzz Cut", "Overlap attempt")));

        // 4. Create Razorpay order & verify real NPCI UPI QR payload is generated
        CreateOrderResponse order = bookingService.createPaymentOrder(principal, created.id());
        assertTrue(order.mockMode());
        assertTrue(order.upiQrPayload().startsWith("upi://pay?pa="));
        assertTrue(order.upiQrPayload().contains("am=399.00"));

        // 5. Tampered signature must fail verification
        assertThrows(ApiException.class, () -> bookingService.verifyPayment(
                principal, new VerifyPaymentRequest(created.id(), order.gatewayOrderId(), "pay_fake", "bad_sig", "UPI")));

        // 6. Valid signature confirms booking
        MockCheckoutResponse checkout = bookingService.simulateMockCheckout(principal, created.id());
        VerifyPaymentResponse verified = bookingService.verifyPayment(
                principal, new VerifyPaymentRequest(created.id(), checkout.gatewayOrderId(),
                        checkout.gatewayPaymentId(), checkout.signature(), "UPI"));
        assertEquals("CONFIRMED", verified.bookingStatus());
        assertEquals(PaymentStatus.PAID, verified.paymentStatus());

        // 7. Idempotent repeat verification stays CONFIRMED
        VerifyPaymentResponse repeat = bookingService.verifyPayment(
                principal, new VerifyPaymentRequest(created.id(), checkout.gatewayOrderId(),
                        checkout.gatewayPaymentId(), checkout.signature(), "UPI"));
        assertTrue(repeat.verified());
        assertEquals("CONFIRMED", repeat.bookingStatus());

        // 8. Cancel (> 2 hours before) triggers 100% refund & frees slot immediately
        BookingResponse cancelled = bookingService.cancelBooking(
                principal, created.id(), new CancelBookingRequest("Plans changed"));
        assertEquals(BookingStatus.CANCELLED, cancelled.status());
        assertNotNull(cancelled.refund());
        assertEquals(100, cancelled.refund().refundPercentage());
        assertEquals(RefundStatus.PROCESSED, cancelled.refund().refundStatus());
        assertEquals(service.getPrice(), cancelled.refund().refundAmount());

        // 9. Slot is immediately bookable again after cancellation
        BookingResponse rebooked = bookingService.createBooking(
                principal, new CreateBookingRequest(barber.getId(), service.getId(), slot, "Classic Taper", "Rebooked!"));
        assertEquals(BookingStatus.PENDING_PAYMENT, rebooked.status());
    }
}
