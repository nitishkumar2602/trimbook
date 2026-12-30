package com.trimbook.repository;

import com.trimbook.entity.Barber;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BarberRepository extends JpaRepository<Barber, Long> {

    List<Barber> findByActiveTrueOrderByRatingDesc();

    Optional<Barber> findByUserId(Long userId);

    /**
     * Serializes concurrent booking attempts for the same barber so overlapping
     * duration slots (e.g. 10:00-10:45 vs 10:30-11:00) can never double-book.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Barber b WHERE b.id = :id")
    Optional<Barber> findByIdForUpdate(@Param("id") Long id);
}
