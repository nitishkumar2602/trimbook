package com.trimbook.service;

import com.trimbook.dto.AdminDtos.AnalyticsResponse;
import com.trimbook.entity.BookingStatus;
import com.trimbook.entity.CancellationRefund;
import com.trimbook.entity.Payment;
import com.trimbook.entity.PaymentStatus;
import com.trimbook.entity.Role;
import com.trimbook.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AdminAnalyticsService {

    private static final Set<PaymentStatus> CAPTURED_STATUSES = Set.of(
            PaymentStatus.PAID,
            PaymentStatus.PARTIALLY_REFUNDED,
            PaymentStatus.REFUNDED
    );

    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final BarberRepository barberRepository;
    private final SalonServiceItemRepository serviceRepository;
    private final PaymentRepository paymentRepository;
    private final CancellationRefundRepository refundRepository;

    public AnalyticsResponse getAnalytics() {
        BigDecimal grossRevenue = paymentRepository.findAll().stream()
                .filter(p -> CAPTURED_STATUSES.contains(p.getStatus()))
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalRefunded = refundRepository.findAll().stream()
                .map(CancellationRefund::getRefundAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long totalCustomers = userRepository.findAll().stream()
                .filter(u -> u.getRole() == Role.CUSTOMER)
                .count();

        long activeServices = serviceRepository.findByActiveTrueOrderByCategoryAscPriceAsc().size();

        return new AnalyticsResponse(
                bookingRepository.count(),
                bookingRepository.countByStatus(BookingStatus.CONFIRMED),
                bookingRepository.countByStatus(BookingStatus.COMPLETED),
                bookingRepository.countByStatus(BookingStatus.CANCELLED),
                bookingRepository.countByStatus(BookingStatus.EXPIRED),
                bookingRepository.countByStatus(BookingStatus.PENDING_PAYMENT),
                totalCustomers,
                barberRepository.count(),
                activeServices,
                grossRevenue,
                totalRefunded,
                grossRevenue.subtract(totalRefunded)
        );
    }
}
