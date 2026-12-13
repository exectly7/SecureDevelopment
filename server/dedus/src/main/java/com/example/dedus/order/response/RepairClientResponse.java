package com.example.dedus.order.response;

import com.example.dedus.user.User;

public record RepairClientResponse(long id, String email) {
    public static RepairClientResponse from(User client) {
        return new RepairClientResponse(client.getId(), client.getEmail());
    }
}
