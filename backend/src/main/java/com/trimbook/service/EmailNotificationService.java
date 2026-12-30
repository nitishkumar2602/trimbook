package com.trimbook.service;

import com.trimbook.entity.Booking;
import com.trimbook.entity.CancellationRefund;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;

@Service
@Slf4j
public class EmailNotificationService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    private final JavaMailSender mailSender;
    private final String mailHost;
    private final String fromAddress;

    public EmailNotificationService(
            @Autowired(required = false) JavaMailSender mailSender,
            @Value("${spring.mail.host:}") String mailHost,
            @Value("${app.mail.from:no-reply@trimbook.com}") String fromAddress) {
        this.mailSender = mailSender;
        this.mailHost = mailHost;
        this.fromAddress = fromAddress;
    }

    @Async
    public void sendBookingConfirmation(Booking booking, String paymentId, String paymentMethod) {
        String subject = "TrimBook Confirmed — Booking #" + booking.getId();
        String body = """
                Hi %s,

                Your haircut appointment is confirmed!

                Booking ID  : #%d
                Service     : %s (%d min)
                Style       : %s
                Barber      : %s
                Date & Time : %s
                Amount Paid : INR %s
                Payment Mode: %s
                Payment Ref : %s

                Cancellation Policy:
                - 2+ hours before: 100%% refund
                - 30 min - 2 hours before: 50%% refund
                - Under 30 min: 0%% refund

                See you soon,
                TrimBook Team
                """.formatted(
                booking.getCustomer().getName(),
                booking.getId(),
                booking.getService().getName(),
                booking.getService().getDurationMinutes(),
                booking.getHaircutStyle() != null ? booking.getHaircutStyle() : "Standard",
                booking.getBarber().getUser().getName(),
                booking.getStartTime().format(FMT),
                booking.getTotalAmount(),
                paymentMethod != null ? paymentMethod : "ONLINE",
                paymentId
        );

        dispatch(booking.getCustomer().getEmail(), subject, body);
    }

    @Async
    public void sendCancellationNotification(Booking booking, CancellationRefund refund) {
        String subject = "TrimBook Cancelled — Booking #" + booking.getId();
        String body = """
                Hi %s,

                Your appointment has been cancelled.

                Booking ID   : #%d
                Service      : %s
                Original Slot: %s
                Refund       : INR %s (%d%%) [%s]
                Refund Ref   : %s

                The slot has been released. Book anytime at TrimBook!

                Regards,
                TrimBook Team
                """.formatted(
                booking.getCustomer().getName(),
                booking.getId(),
                booking.getService().getName(),
                booking.getStartTime().format(FMT),
                refund.getRefundAmount(),
                refund.getRefundPercentage(),
                refund.getRefundStatus(),
                refund.getGatewayRefundId() != null ? refund.getGatewayRefundId() : "N/A"
        );

        dispatch(booking.getCustomer().getEmail(), subject, body);
    }

    private void dispatch(String to, String subject, String body) {
        if (mailSender == null || mailHost == null || mailHost.isBlank()) {
            log.info("[Sandbox Email] To: {} | Subject: {}\n{}", to, subject, body);
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
            log.info("Sent email '{}' to {}", subject, to);
        } catch (Exception e) {
            log.warn("Failed to send email '{}' to {}: {}", subject, to, e.getMessage());
        }
    }
}
