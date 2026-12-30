package com.trimbook.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;

@Service
public class CancellationPolicyService {

    private final long fullRefundHours;
    private final long partialRefundMinutes;
    private final int partialRefundPercent;

    public CancellationPolicyService(
            @Value("${app.booking.full-refund-hours:2}") long fullRefundHours,
            @Value("${app.booking.partial-refund-minutes:30}") long partialRefundMinutes,
            @Value("${app.booking.partial-refund-percent:50}") int partialRefundPercent) {
        this.fullRefundHours = fullRefundHours;
        this.partialRefundMinutes = partialRefundMinutes;
        this.partialRefundPercent = partialRefundPercent;
    }

    public RefundCalculation calculate(LocalDateTime appointmentStart, BigDecimal totalAmount, LocalDateTime cancelledAt) {
        long minutesBefore = Duration.between(cancelledAt, appointmentStart).toMinutes();

        if (minutesBefore >= fullRefundHours * 60) {
            BigDecimal amount = totalAmount.setScale(2, RoundingMode.HALF_UP);
            return new RefundCalculation(100, amount,
                    "Full refund (100%) — cancelled at least " + fullRefundHours + " hours before the appointment.");
        }

        if (minutesBefore >= partialRefundMinutes) {
            BigDecimal amount = totalAmount
                    .multiply(BigDecimal.valueOf(partialRefundPercent))
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            return new RefundCalculation(partialRefundPercent, amount,
                    "Partial refund (" + partialRefundPercent + "%) — cancelled between "
                            + partialRefundMinutes + " min and " + fullRefundHours + " hours before the appointment.");
        }

        return new RefundCalculation(0, BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                "No refund (0%) — cancelled less than " + partialRefundMinutes + " minutes before the appointment.");
    }

    public record RefundCalculation(int percentage, BigDecimal amount, String description) {}
}
