package com.example.dedus.auth.smtp;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@EnableAsync
public class VerificationMailSender {
    private static final Logger log = LoggerFactory.getLogger(VerificationMailSender.class);

    public record CodeIssued(String email, String code, boolean reset) {}

    private final JavaMailSender mailSender;
    private final String sender;

    public VerificationMailSender(
            JavaMailSender mailSender,
            @Value("${spring.mail.username}") String sender
    ) {
        this.mailSender = mailSender;
        this.sender = sender;
    }

    @Async
    @TransactionalEventListener
    public void sendCode(CodeIssued event) {
        var message = new SimpleMailMessage();
        message.setFrom(sender);
        message.setTo(event.email());
        message.setSubject(event.reset() ? "Сброс пароля" : "Подтверждение почты");
        message.setText("Ваш код: " + event.code() + ". Он действует 10 минут.");
        try {
            mailSender.send(message);
        } catch (MailException ex) {
            log.warn("Code delivery failed: {}", ex.getClass().getSimpleName());
        }
    }
}
