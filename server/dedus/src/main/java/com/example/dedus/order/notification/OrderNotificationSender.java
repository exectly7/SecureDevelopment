package com.example.dedus.order.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;

@Service
@EnableScheduling
public class OrderNotificationSender {
    private static final Logger log = LoggerFactory.getLogger(OrderNotificationSender.class);

    private final OrderNotificationRepository notifications;
    private final JavaMailSender mailSender;
    private final String sender;
    private final String accountUrl;
    private final int maxAttempts;
    private final Duration retryDelay;

    public OrderNotificationSender(OrderNotificationRepository notifications, JavaMailSender mailSender,
                                   @Value("${spring.mail.username}") String sender,
                                   @Value("${orders.mail.account-url}") String accountUrl,
                                   @Value("${orders.mail.max-attempts}") int maxAttempts,
                                   @Value("${orders.mail.retry-delay}") Duration retryDelay) {
        this.notifications = notifications;
        this.mailSender = mailSender;
        this.sender = sender;
        this.accountUrl = accountUrl;
        this.maxAttempts = maxAttempts;
        this.retryDelay = retryDelay;
    }

    @Scheduled(fixedDelayString = "${orders.mail.poll-delay:2s}",
               initialDelayString = "${orders.mail.initial-delay:2s}")
    @Transactional
    public void sendNext() {
        var job = notifications.lockNextPending().orElse(null);
        if (job == null) {
            return;
        }
        var owner = job.getOrder().getClient();
        if (!owner.isEmailVerified()) {
            job.recordFailure(maxAttempts, retryDelay);
            return;
        }

        var type = job.getType();
        var message = new SimpleMailMessage();
        message.setFrom(sender);
        message.setTo(owner.getEmail());
        message.setSubject(type.subject);
        message.setText(type.text + "\n\nВойти в личный кабинет: " + accountUrl);
        try {
            mailSender.send(message);
            job.markSent();
        } catch (MailException ex) {
            job.recordFailure(maxAttempts, retryDelay);
            log.warn("Order notification {} failed: {}", type, ex.getClass().getSimpleName());
        }
    }
}
