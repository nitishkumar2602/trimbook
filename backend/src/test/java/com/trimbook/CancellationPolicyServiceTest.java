package com.trimbook;

import com.trimbook.service.CancellationPolicyService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CancellationPolicyServiceTest {

    private final CancellationPolicyService policy = new CancellationPolicyService(2, 30, 50);

    @Test
    void fullRefundWhenCancelledMoreThanTwoHoursBefore() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 30, 10, 0);
        LocalDateTime start = now.plusHours(3);

        var result = policy.calculate(start, new BigDecimal("500.00"), now);
        assertEquals(100, result.percentage());
        assertEquals(new BigDecimal("500.00"), result.amount());
    }

    @Test
    void partialRefundWhenCancelledBetweenThirtyMinutesAndTwoHours() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 30, 10, 0);
        LocalDateTime start = now.plusMinutes(90);

        var result = policy.calculate(start, new BigDecimal("599.00"), now);
        assertEquals(50, result.percentage());
        assertEquals(new BigDecimal("299.50"), result.amount());
    }

    @Test
    void zeroRefundWhenCancelledUnderThirtyMinutesBefore() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 30, 10, 0);
        LocalDateTime start = now.plusMinutes(20);

        var result = policy.calculate(start, new BigDecimal("499.00"), now);
        assertEquals(0, result.percentage());
        assertEquals(new BigDecimal("0.00"), result.amount());
    }
}
