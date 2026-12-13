package com.example.dedus.order.model;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum RepairDecision {
    ACCEPT,
    DECLINE;

    @JsonCreator
    public static RepairDecision fromString(String value) {
        return valueOf(value);
    }
}
