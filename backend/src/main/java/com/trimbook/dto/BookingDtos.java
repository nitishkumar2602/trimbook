package com.trimbook.dto;

import com.trimbook.entity.BookingStatus;
import com.trimbook.entity.PaymentStatus;
import com.trimbook.entity.RefundStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class BookingDtos {

    public record CreateBookingRequest(
            @NotNull Long barberId,
            @NotNull Long serviceId,
            @NotNull LocalDateTime startTime,
            @Size(max = 80) String haircutStyle,
            @Size(max = 400) String notes
    ) {}

    public record CancelBookingRequest(
            @Size(max = 400) String reason
    ) {}

    public record PaymentSummary(
            String gatewayOrderId,
            String gatewayPaymentId,
            BigDecimal amount,
            String currency,
            PaymentStatus status,
            String paymentMethod,
            Boolean signatureVerified
    ) {}

    public record RefundSummary(
            String reason,
            LocalDateTime cancelledAt,
            Integer refundPercentage,
            BigDecimal refundAmount,
            String gatewayRefundId,
            RefundStatus refundStatus
    ) {}

    public record BookingResponse(
            Long id,
            Long customerId,
            String customerName,
            String customerEmail,
            Long barberId,
            String barberName,
            Long serviceId,
            String serviceName,
            Integer durationMinutes,
            LocalDateTime startTime,
            LocalDateTime endTime,
            BookingStatus status,
            LocalDateTime holdExpiresAt,
            BigDecimal totalAmount,
            String haircutStyle,
            String notes,
            PaymentSummary payment,
            RefundSummary refund,
            LocalDateTime createdAt
    ) {}

    public record RefundPreviewResponse(
            Long bookingId,
            Integer refundPercentage,
            BigDecimal refundAmount,
            String policyDescription
    ) {}

    public record UpdateBookingStatusRequest(
            @NotNull BookingStatus status
    ) {}
}
