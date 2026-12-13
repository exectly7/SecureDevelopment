package com.example.dedus.order.request;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateOrderRequest(
        @NotNull @Positive Long clientId,
        @NotBlank @Size(max = 120) String model,
        @NotBlank @Size(max = 255) String description
) {
    @JsonAnySetter
    void rejectUnknownField(String name, Object value) {
        throw new IllegalArgumentException("Unexpected order field: " + name);
    }
}
