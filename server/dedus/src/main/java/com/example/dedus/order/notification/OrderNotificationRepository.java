package com.example.dedus.order.notification;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface OrderNotificationRepository extends JpaRepository<OrderNotification, Long> {
    @Query(value = """
            select * from order_notifications
            where status = 'PENDING' and next_attempt_at <= current_timestamp
            order by next_attempt_at, id
            limit 1 for update skip locked
            """, nativeQuery = true)
    Optional<OrderNotification> lockNextPending();
}
