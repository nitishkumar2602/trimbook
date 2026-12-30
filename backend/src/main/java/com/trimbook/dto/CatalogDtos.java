package com.trimbook.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalTime;

public class CatalogDtos {

    public record ServiceResponse(
            Long id,
            String name,
            String description,
            String category,
            Integer durationMinutes,
            BigDecimal price,
            Boolean active
    ) {}

    public record ServiceRequest(
            @NotBlank @Size(max = 120) String name,
            @Size(max = 500) String description,
            @NotBlank @Size(max = 60) String category,
            @NotNull @Min(10) @Max(240) Integer durationMinutes,
            @NotNull @DecimalMin("1.00") BigDecimal price,
            Boolean active
    ) {}

    public record BarberResponse(
            Long id,
            Long userId,
            String name,
            String email,
            String specialization,
            String bio,
            Integer experienceYears,
            BigDecimal rating,
            Boolean active
    ) {}

    public record AvailabilityResponse(
            Long id,
            DayOfWeek dayOfWeek,
            LocalTime startTime,
            LocalTime endTime,
            Boolean dayOff
    ) {}

    public record AvailabilityUpdateRequest(
            @NotNull DayOfWeek dayOfWeek,
            @NotNull LocalTime startTime,
            @NotNull LocalTime endTime,
            @NotNull Boolean dayOff
    ) {}

    public record TimeSlotResponse(
            String startTime,
            String endTime,
            String label,
            boolean available
    ) {}
}
