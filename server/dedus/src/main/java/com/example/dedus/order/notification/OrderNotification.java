package com.example.dedus.order.notification;

import com.example.dedus.order.model.RepairOrder;
import jakarta.persistence.*;

import java.time.Duration;
import java.time.Instant;

@Entity
@Table(name = "order_notifications", indexes = @Index(columnList = "status, next_attempt_at, id"))
public class OrderNotification {
    enum Status { PENDING, SENT, FAILED }

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private RepairOrder order;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.PENDING;

    private int attempts;

    @Column(name = "next_attempt_at", nullable = false)
    private Instant nextAttemptAt = Instant.now();

    protected OrderNotification() {
    }

    public OrderNotification(RepairOrder order, NotificationType type) {
        this.order = order;
        this.type = type;
    }

    RepairOrder getOrder() {
        return order;
    }

    NotificationType getType() {
        return type;
    }

    void markSent() {
        attempts++;
        status = Status.SENT;
    }

    void recordFailure(int maxAttempts, Duration retryDelay) {
        attempts++;
        if (attempts >= maxAttempts) {
            status = Status.FAILED;
        } else {
            nextAttemptAt = Instant.now().plus(retryDelay);
        }
    }
}
