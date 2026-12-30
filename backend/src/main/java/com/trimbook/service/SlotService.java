package com.trimbook.service;

import com.trimbook.dto.CatalogDtos.TimeSlotResponse;
import com.trimbook.entity.BarberAvailability;
import com.trimbook.entity.Booking;
import com.trimbook.entity.BookingStatus;
import com.trimbook.entity.SalonServiceItem;
import com.trimbook.exception.ResourceNotFoundException;
import com.trimbook.repository.BarberAvailabilityRepository;
import com.trimbook.repository.BarberRepository;
import com.trimbook.repository.BookingRepository;
import com.trimbook.repository.SalonServiceItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class SlotService {

    public static final Set<BookingStatus> BLOCKING_STATUSES = Set.of(
            BookingStatus.PENDING_PAYMENT,
            BookingStatus.CONFIRMED,
            BookingStatus.COMPLETED
    );

    private static final DateTimeFormatter LABEL_FMT = DateTimeFormatter.ofPattern("hh:mm a");

    private final BarberRepository barberRepository;
    private final SalonServiceItemRepository serviceRepository;
    private final BarberAvailabilityRepository availabilityRepository;
    private final BookingRepository bookingRepository;

    @Value("${app.booking.slot-interval-minutes:30}")
    private int slotIntervalMinutes;

    public List<TimeSlotResponse> getAvailableSlots(Long barberId, Long serviceId, LocalDate date) {
        if (!barberRepository.existsById(barberId)) {
            throw new ResourceNotFoundException("Barber not found");
        }
        SalonServiceItem service = serviceRepository.findById(serviceId)
                .orElseThrow(() -> new ResourceNotFoundException("Service not found"));

        BarberAvailability availability = availabilityRepository
                .findByBarberIdAndDayOfWeek(barberId, date.getDayOfWeek())
                .orElse(null);

        if (availability == null || Boolean.TRUE.equals(availability.getDayOff())) {
            return List.of();
        }

        LocalDateTime dayStart = LocalDateTime.of(date, availability.getStartTime());
        LocalDateTime dayEnd = LocalDateTime.of(date, availability.getEndTime());
        LocalDateTime now = LocalDateTime.now();

        List<Booking> existing = bookingRepository.findOverlappingBookings(
                barberId, BLOCKING_STATUSES, dayStart, dayEnd);

        List<TimeSlotResponse> slots = new ArrayList<>();
        LocalDateTime cursor = dayStart;
        int duration = service.getDurationMinutes();

        while (!cursor.plusMinutes(duration).isAfter(dayEnd)) {
            LocalDateTime slotEnd = cursor.plusMinutes(duration);
            LocalDateTime slotStart = cursor;

            boolean inFuture = slotStart.isAfter(now);
            boolean overlaps = existing.stream().anyMatch(b -> {
                if (b.getStatus() == BookingStatus.PENDING_PAYMENT
                        && b.getHoldExpiresAt() != null
                        && !b.getHoldExpiresAt().isAfter(now)) {
                    return false;
                }
                return b.getStartTime().isBefore(slotEnd) && b.getEndTime().isAfter(slotStart);
            });

            slots.add(new TimeSlotResponse(
                    slotStart.toString(),
                    slotEnd.toString(),
                    slotStart.format(LABEL_FMT),
                    inFuture && !overlaps
            ));
            cursor = cursor.plusMinutes(slotIntervalMinutes);
        }

        return slots;
    }
}
