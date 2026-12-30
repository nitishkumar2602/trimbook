package com.trimbook.repository;

import com.trimbook.entity.CancellationRefund;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CancellationRefundRepository extends JpaRepository<CancellationRefund, Long> {
    Optional<CancellationRefund> findByBookingId(Long bookingId);
}
