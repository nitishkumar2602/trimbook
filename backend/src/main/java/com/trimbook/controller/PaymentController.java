package com.trimbook.controller;

import com.trimbook.dto.PaymentDtos.*;
import com.trimbook.security.UserPrincipal;
import com.trimbook.service.BookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final BookingService bookingService;

    @PostMapping("/order")
    public CreateOrderResponse createOrder(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateOrderRequest request) {
        return bookingService.createPaymentOrder(principal, request.bookingId());
    }

    @PostMapping("/verify")
    public VerifyPaymentResponse verifyPayment(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody VerifyPaymentRequest request) {
        return bookingService.verifyPayment(principal, request);
    }

    @PostMapping("/mock-checkout/{bookingId}")
    public MockCheckoutResponse mockCheckout(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long bookingId) {
        return bookingService.simulateMockCheckout(principal, bookingId);
    }
}
