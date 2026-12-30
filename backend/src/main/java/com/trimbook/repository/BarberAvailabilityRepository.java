package com.trimbook.repository;

import com.trimbook.entity.BarberAvailability;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;

public interface BarberAvailabilityRepository extends JpaRepository<BarberAvailability, Long> {
    List<BarberAvailability> findByBarberIdOrderByDayOfWeekAsc(Long barberId);
    Optional<BarberAvailability> findByBarberIdAndDayOfWeek(Long barberId, DayOfWeek dayOfWeek);
}
