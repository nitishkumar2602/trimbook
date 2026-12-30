package com.trimbook.repository;

import com.trimbook.entity.Booking;
import com.trimbook.entity.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @Query("""
            SELECT b FROM Booking b
            JOIN FETCH b.barber br
            JOIN FETCH br.user
            JOIN FETCH b.service
            JOIN FETCH b.customer
            WHERE b.customer.id = :customerId
            ORDER BY b.startTime DESC
            """)
    List<Booking> findByCustomerIdWithDetails(@Param("customerId") Long customerId);

    @Query("""
            SELECT b FROM Booking b
            JOIN FETCH b.barber br
            JOIN FETCH br.user
            JOIN FETCH b.service
            JOIN FETCH b.customer
            WHERE b.barber.id = :barberId
              AND b.startTime >= :from
              AND b.startTime < :to
            ORDER BY b.startTime ASC
            """)
    List<Booking> findByBarberIdAndRange(
            @Param("barberId") Long barberId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    @Query("""
            SELECT b FROM Booking b
            JOIN FETCH b.barber br
            JOIN FETCH br.user
            JOIN FETCH b.service
            JOIN FETCH b.customer
            WHERE b.id = :id
            """)
    Optional<Booking> findByIdWithDetails(@Param("id") Long id);

    @Query("""
            SELECT b FROM Booking b
            WHERE b.barber.id = :barberId
              AND b.status IN :activeStatuses
              AND b.startTime < :endTime
              AND b.endTime > :startTime
            """)
    List<Booking> findOverlappingBookings(
            @Param("barberId") Long barberId,
            @Param("activeStatuses") Collection<BookingStatus> activeStatuses,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);

    @Query("""
            SELECT b FROM Booking b
            WHERE b.status = :status
              AND b.holdExpiresAt IS NOT NULL
              AND b.holdExpiresAt <= :now
            """)
    List<Booking> findExpiredHolds(
            @Param("status") BookingStatus status,
            @Param("now") LocalDateTime now);

    @Query("""
            SELECT b FROM Booking b
            JOIN FETCH b.barber br
            JOIN FETCH br.user
            JOIN FETCH b.service
            JOIN FETCH b.customer
            ORDER BY b.createdAt DESC
            """)
    List<Booking> findAllWithDetails();

    long countByStatus(BookingStatus status);
}
