package com.trimbook.service;

import com.trimbook.dto.CatalogDtos.*;
import com.trimbook.entity.Barber;
import com.trimbook.entity.BarberAvailability;
import com.trimbook.entity.SalonServiceItem;
import com.trimbook.exception.ApiException;
import com.trimbook.exception.ResourceNotFoundException;
import com.trimbook.repository.BarberAvailabilityRepository;
import com.trimbook.repository.BarberRepository;
import com.trimbook.repository.SalonServiceItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CatalogService {

    private final SalonServiceItemRepository serviceRepository;
    private final BarberRepository barberRepository;
    private final BarberAvailabilityRepository availabilityRepository;

    public List<ServiceResponse> getActiveServices() {
        return serviceRepository.findByActiveTrueOrderByCategoryAscPriceAsc().stream()
                .map(this::toServiceResponse)
                .toList();
    }

    public List<ServiceResponse> getAllServices() {
        return serviceRepository.findAll().stream()
                .map(this::toServiceResponse)
                .toList();
    }

    @Transactional
    public ServiceResponse createService(ServiceRequest req) {
        serviceRepository.findByNameIgnoreCase(req.name()).ifPresent(s -> {
            throw new ApiException(HttpStatus.CONFLICT, "Service name already exists");
        });
        SalonServiceItem item = SalonServiceItem.builder()
                .name(req.name().trim())
                .description(req.description())
                .category(req.category().trim())
                .durationMinutes(req.durationMinutes())
                .price(req.price())
                .active(req.active() == null || req.active())
                .build();
        return toServiceResponse(serviceRepository.save(item));
    }

    @Transactional
    public ServiceResponse updateService(Long id, ServiceRequest req) {
        SalonServiceItem item = serviceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Service not found"));
        item.setName(req.name().trim());
        item.setDescription(req.description());
        item.setCategory(req.category().trim());
        item.setDurationMinutes(req.durationMinutes());
        item.setPrice(req.price());
        if (req.active() != null) {
            item.setActive(req.active());
        }
        return toServiceResponse(serviceRepository.save(item));
    }

    public List<BarberResponse> getActiveBarbers() {
        return barberRepository.findByActiveTrueOrderByRatingDesc().stream()
                .map(this::toBarberResponse)
                .toList();
    }

    public List<AvailabilityResponse> getBarberAvailability(Long barberId) {
        return availabilityRepository.findByBarberIdOrderByDayOfWeekAsc(barberId).stream()
                .map(a -> new AvailabilityResponse(a.getId(), a.getDayOfWeek(), a.getStartTime(), a.getEndTime(), a.getDayOff()))
                .toList();
    }

    @Transactional
    public AvailabilityResponse updateBarberAvailability(Long barberId, AvailabilityUpdateRequest req) {
        if (!req.dayOff() && !req.startTime().isBefore(req.endTime())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Start time must be before end time");
        }
        Barber barber = barberRepository.findById(barberId)
                .orElseThrow(() -> new ResourceNotFoundException("Barber not found"));

        BarberAvailability availability = availabilityRepository
                .findByBarberIdAndDayOfWeek(barberId, req.dayOfWeek())
                .orElseGet(() -> BarberAvailability.builder()
                        .barber(barber)
                        .dayOfWeek(req.dayOfWeek())
                        .build());

        availability.setStartTime(req.startTime());
        availability.setEndTime(req.endTime());
        availability.setDayOff(req.dayOff());
        availability = availabilityRepository.save(availability);

        return new AvailabilityResponse(
                availability.getId(),
                availability.getDayOfWeek(),
                availability.getStartTime(),
                availability.getEndTime(),
                availability.getDayOff());
    }

    private ServiceResponse toServiceResponse(SalonServiceItem s) {
        return new ServiceResponse(s.getId(), s.getName(), s.getDescription(), s.getCategory(),
                s.getDurationMinutes(), s.getPrice(), s.getActive());
    }

    private BarberResponse toBarberResponse(Barber b) {
        return new BarberResponse(b.getId(), b.getUser().getId(), b.getUser().getName(), b.getUser().getEmail(),
                b.getSpecialization(), b.getBio(), b.getExperienceYears(), b.getRating(), b.getActive());
    }
}
