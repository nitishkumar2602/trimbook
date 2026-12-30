package com.trimbook.controller;

import com.trimbook.dto.AdminDtos.AnalyticsResponse;
import com.trimbook.dto.BookingDtos.BookingResponse;
import com.trimbook.dto.CatalogDtos.ServiceRequest;
import com.trimbook.dto.CatalogDtos.ServiceResponse;
import com.trimbook.service.AdminAnalyticsService;
import com.trimbook.service.BookingService;
import com.trimbook.service.CatalogService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminAnalyticsService analyticsService;
    private final BookingService bookingService;
    private final CatalogService catalogService;

    @GetMapping("/analytics")
    public AnalyticsResponse getAnalytics() {
        return analyticsService.getAnalytics();
    }

    @GetMapping("/bookings")
    public List<BookingResponse> getAllBookings() {
        return bookingService.getAllBookings();
    }

    @GetMapping("/services")
    public List<ServiceResponse> getAllServices() {
        return catalogService.getAllServices();
    }

    @PostMapping("/services")
    public ResponseEntity<ServiceResponse> createService(@Valid @RequestBody ServiceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogService.createService(request));
    }

    @PutMapping("/services/{id}")
    public ServiceResponse updateService(@PathVariable Long id, @Valid @RequestBody ServiceRequest request) {
        return catalogService.updateService(id, request);
    }
}
