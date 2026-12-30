package com.trimbook.controller;

import com.trimbook.dto.BookingDtos.BookingResponse;
import com.trimbook.dto.BookingDtos.UpdateBookingStatusRequest;
import com.trimbook.dto.CatalogDtos.AvailabilityResponse;
import com.trimbook.dto.CatalogDtos.AvailabilityUpdateRequest;
import com.trimbook.entity.Barber;
import com.trimbook.exception.ApiException;
import com.trimbook.repository.BarberRepository;
import com.trimbook.security.UserPrincipal;
import com.trimbook.service.BookingService;
import com.trimbook.service.CatalogService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/barber")
@RequiredArgsConstructor
public class BarberController {

    private final BookingService bookingService;
    private final CatalogService catalogService;
    private final BarberRepository barberRepository;

    @GetMapping("/schedule")
    public List<BookingResponse> getSchedule(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LocalDate target = date != null ? date : LocalDate.now();
        LocalDateTime from = target.atStartOfDay();
        LocalDateTime to = target.plusDays(7).atStartOfDay();
        return bookingService.getBarberSchedule(principal, from, to);
    }

    @PatchMapping("/bookings/{bookingId}/status")
    public BookingResponse updateStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long bookingId,
            @Valid @RequestBody UpdateBookingStatusRequest request) {
        return bookingService.updateBookingStatus(principal, bookingId, request.status());
    }

    @GetMapping("/availability")
    public List<AvailabilityResponse> getMyAvailability(@AuthenticationPrincipal UserPrincipal principal) {
        Barber barber = barberRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "No barber profile linked to this account"));
        return catalogService.getBarberAvailability(barber.getId());
    }

    @PutMapping("/availability")
    public AvailabilityResponse updateMyAvailability(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody AvailabilityUpdateRequest request) {
        Barber barber = barberRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "No barber profile linked to this account"));
        return catalogService.updateBarberAvailability(barber.getId(), request);
    }
}
