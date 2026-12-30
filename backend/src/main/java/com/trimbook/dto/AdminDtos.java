package com.trimbook.dto;

import java.math.BigDecimal;

public class AdminDtos {

    public record AnalyticsResponse(
            long totalBookings,
            long confirmedBookings,
            long completedBookings,
            long cancelledBookings,
            long expiredBookings,
            long pendingPaymentBookings,
            long totalCustomers,
            long totalBarbers,
            long activeServices,
            BigDecimal grossRevenue,
            BigDecimal totalRefunded,
            BigDecimal netRevenue
    ) {}
}
