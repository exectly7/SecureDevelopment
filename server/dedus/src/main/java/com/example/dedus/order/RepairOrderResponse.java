package com.example.dedus.order;

import java.time.Instant;

public record RepairOrderResponse(
        int id,
        long clientId,
        String model,
        String description,
        RepairStatus status,
        Instant createdAt
) {
    static RepairOrderResponse from(RepairOrder order) {
        return new RepairOrderResponse(order.getId(), order.getClient().getId(),
                order.getDevice().getModel(), order.getDescription(),
                order.getRepairStatus(), order.getCreatedAt());
    }
}
