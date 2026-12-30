package com.trimbook.controller;

import com.trimbook.dto.BookingDtos.*;
import com.trimbook.security.UserPrincipal;
import com.trimbook.service.BookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    @PostMapping
    public ResponseEntity<BookingResponse> createBooking(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateBookingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bookingService.createBooking(principal, request));
    }

    @GetMapping("/my")
    public List<BookingResponse> getMyBookings(@AuthenticationPrincipal UserPrincipal principal) {
        return bookingService.getMyBookings(principal);
    }

    @GetMapping("/{id}")
    public BookingResponse getBooking(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        return bookingService.getBookingById(principal, id);
    }

    @GetMapping("/{id}/cancel-preview")
    public RefundPreviewResponse previewCancellation(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        return bookingService.previewCancellation(principal, id);
    }

    @PostMapping("/{id}/cancel")
    public BookingResponse cancelBooking(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody(required = false) CancelBookingRequest request) {
        return bookingService.cancelBooking(principal, id, request);
    }
}
