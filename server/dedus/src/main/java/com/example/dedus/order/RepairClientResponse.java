package com.example.dedus.order;

import com.example.dedus.user.User;

public record RepairClientResponse(long id, String email) {
    static RepairClientResponse from(User client) {
        return new RepairClientResponse(client.getId(), client.getEmail());
    }
}
