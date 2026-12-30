package com.trimbook.controller;

import com.trimbook.dto.CatalogDtos.*;
import com.trimbook.service.CatalogService;
import com.trimbook.service.SlotService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/catalog")
@RequiredArgsConstructor
public class CatalogController {

    private final CatalogService catalogService;
    private final SlotService slotService;

    @GetMapping("/services")
    public List<ServiceResponse> getServices() {
        return catalogService.getActiveServices();
    }

    @GetMapping("/barbers")
    public List<BarberResponse> getBarbers() {
        return catalogService.getActiveBarbers();
    }

    @GetMapping("/barbers/{barberId}/availability")
    public List<AvailabilityResponse> getBarberAvailability(@PathVariable Long barberId) {
        return catalogService.getBarberAvailability(barberId);
    }

    @GetMapping("/slots")
    public List<TimeSlotResponse> getAvailableSlots(
            @RequestParam Long barberId,
            @RequestParam Long serviceId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return slotService.getAvailableSlots(barberId, serviceId, date);
    }
}
