package com.example.dedus.order.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ChangeClientRequest(@NotNull @Positive Long clientId) {
}
