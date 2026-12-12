package com.example.dedus.order.response;

import com.example.dedus.order.model.RepairOrder;
import com.example.dedus.order.model.RepairStatus;
import java.time.Instant;

public record RepairOrderResponse(
        int id,
        long clientId,
        String model,
        String description,
        RepairStatus status,
        Instant createdAt
) {
    public static RepairOrderResponse from(RepairOrder order) {
        return new RepairOrderResponse(order.getId(), order.getClient().getId(),
                order.getDevice().getModel(), order.getDescription(),
                order.getRepairStatus(), order.getCreatedAt());
    }
}
