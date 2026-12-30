package com.trimbook.dto;

import com.trimbook.entity.PaymentStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class PaymentDtos {

    public record CreateOrderRequest(
            @NotNull Long bookingId
    ) {}

    public record CreateOrderResponse(
            Long bookingId,
            String gatewayOrderId,
            BigDecimal amount,
            long amountInPaise,
            String currency,
            String keyId,
            boolean mockMode,
            String merchantUpiId,
            String merchantName,
            String upiQrPayload,
            String demoSignatureHint
    ) {}

    public record VerifyPaymentRequest(
            @NotNull Long bookingId,
            @NotBlank String gatewayOrderId,
            @NotBlank String gatewayPaymentId,
            @NotBlank String signature,
            String paymentMethod
    ) {}

    public record VerifyPaymentResponse(
            Long bookingId,
            String gatewayOrderId,
            String gatewayPaymentId,
            PaymentStatus paymentStatus,
            String bookingStatus,
            boolean verified,
            String message
    ) {}

    /**
     * Sandbox helper endpoint so the demo UI can generate a valid HMAC-SHA256
     * signature without exposing secrets in the browser. Disabled when mockMode=false.
     */
    public record MockCheckoutResponse(
            Long bookingId,
            String gatewayOrderId,
            String gatewayPaymentId,
            String signature
    ) {}
}
