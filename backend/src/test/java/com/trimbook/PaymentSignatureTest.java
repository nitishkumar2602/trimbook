package com.trimbook;

import com.trimbook.service.PaymentGatewayService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PaymentSignatureTest {

    private final PaymentGatewayService gateway = new PaymentGatewayService("", "", "test_secret_123", true);

    @Test
    void validHmacSignaturePassesVerification() {
        String orderId = "order_mock_abc123";
        String paymentId = "pay_mock_xyz789";
        String signature = gateway.computeSignature(orderId, paymentId);

        assertTrue(gateway.verifyPaymentSignature(orderId, paymentId, signature));
    }

    @Test
    void tamperedSignatureFailsVerification() {
        String orderId = "order_mock_abc123";
        String paymentId = "pay_mock_xyz789";

        assertFalse(gateway.verifyPaymentSignature(orderId, paymentId, "0000deadbeef"));
        assertFalse(gateway.verifyPaymentSignature(orderId, "pay_mock_tampered",
                gateway.computeSignature(orderId, paymentId)));
    }
}
