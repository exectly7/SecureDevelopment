package com.example.dedus.auth.smtp;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class VerificationMailSender {

    public record CodeIssued(String email, String code) {}

    private final JavaMailSender mailSender;
    private final String sender;

    public VerificationMailSender(
            JavaMailSender mailSender,
            @Value("${spring.mail.username}") String sender
    ) {
        this.mailSender = mailSender;
        this.sender = sender;
    }

    @TransactionalEventListener
    public void sendCode(CodeIssued event) {
        var message = new SimpleMailMessage();
        message.setFrom(sender);
        message.setTo(event.email());
        message.setSubject("Подтверждение почты");
        message.setText("Ваш код: " + event.code() + ". Он действует 10 минут.");
        mailSender.send(message);
    }
}