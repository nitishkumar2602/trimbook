package com.trimbook.service;

import com.trimbook.exception.ApiException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;

@Service
@Slf4j
public class PaymentGatewayService {

    private final String keyId;
    private final String keySecret;
    private final String mockSecret;
    private final boolean mockMode;
    private final RestClient restClient;

    public PaymentGatewayService(
            @Value("${app.razorpay.key-id:}") String keyId,
            @Value("${app.razorpay.key-secret:}") String keySecret,
            @Value("${app.razorpay.mock-secret}") String mockSecret,
            @Value("${app.razorpay.mock-enabled:true}") boolean mockEnabled) {
        this.keyId = keyId;
        this.keySecret = keySecret;
        this.mockSecret = mockSecret;
        this.mockMode = mockEnabled || keyId == null || keyId.isBlank() || keySecret == null || keySecret.isBlank();
        this.restClient = this.mockMode ? null : RestClient.builder().baseUrl("https://api.razorpay.com/v1").build();
    }

    public boolean isMockMode() {
        return mockMode;
    }

    public String getPublicKeyId() {
        return mockMode ? "rzp_test_sandbox" : keyId;
    }

    public String createOrder(Long bookingId, BigDecimal amount, String currency) {
        long amountInPaise = amount.multiply(BigDecimal.valueOf(100)).longValueExact();

        if (mockMode) {
            String orderId = "order_mock_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);
            log.info("[Sandbox Payment] Created mock Razorpay order {} for booking {} ({} paise)", orderId, bookingId, amountInPaise);
            return orderId;
        }

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = restClient.post()
                    .uri("/orders")
                    .header("Authorization", basicAuthHeader())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "amount", amountInPaise,
                            "currency", currency,
                            "receipt", "trimbook_booking_" + bookingId
                    ))
                    .retrieve()
                    .body(Map.class);

            if (response == null || response.get("id") == null) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Failed to create Razorpay order");
            }
            return response.get("id").toString();
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Payment gateway error: " + e.getMessage());
        }
    }

    public boolean verifyPaymentSignature(String orderId, String paymentId, String providedSignature) {
        if (orderId == null || paymentId == null || providedSignature == null) {
            return false;
        }
        String expected = computeSignature(orderId, paymentId);
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                providedSignature.trim().toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
    }

    public String computeSignature(String orderId, String paymentId) {
        String payload = orderId + "|" + paymentId;
        String secret = mockMode ? mockSecret : keySecret;
        return hmacSha256Hex(payload, secret);
    }

    public String initiateRefund(String gatewayPaymentId, BigDecimal refundAmount) {
        if (mockMode) {
            String refundId = "rfnd_mock_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);
            log.info("[Sandbox Refund] Processed mock refund {} of {} INR for payment {}", refundId, refundAmount, gatewayPaymentId);
            return refundId;
        }

        long amountInPaise = refundAmount.multiply(BigDecimal.valueOf(100)).longValueExact();
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = restClient.post()
                    .uri("/payments/{id}/refund", gatewayPaymentId)
                    .header("Authorization", basicAuthHeader())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("amount", amountInPaise))
                    .retrieve()
                    .body(Map.class);

            if (response == null || response.get("id") == null) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Failed to process Razorpay refund");
            }
            return response.get("id").toString();
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Refund gateway error: " + e.getMessage());
        }
    }

    private String basicAuthHeader() {
        String creds = keyId + ":" + keySecret;
        return "Basic " + Base64.getEncoder().encodeToString(creds.getBytes(StandardCharsets.UTF_8));
    }

    private String hmacSha256Hex(String payload, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new IllegalStateException("Unable to compute HMAC-SHA256 signature", e);
        }
    }
}
