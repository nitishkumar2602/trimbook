package com.trimbook.service;

import com.trimbook.entity.Booking;
import com.trimbook.entity.BookingStatus;
import com.trimbook.repository.BookingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class HoldExpiryScheduler {

    private final BookingRepository bookingRepository;

    @Scheduled(fixedDelayString = "${app.booking.expiry-check-ms:60000}")
    @Transactional
    public int releaseExpiredHolds() {
        List<Booking> expired = bookingRepository.findExpiredHolds(BookingStatus.PENDING_PAYMENT, LocalDateTime.now());
        if (expired.isEmpty()) {
            return 0;
        }
        for (Booking booking : expired) {
            booking.setStatus(BookingStatus.EXPIRED);
        }
        bookingRepository.saveAll(expired);
        log.info("Released {} expired slot hold(s)", expired.size());
        return expired.size();
    }
}
