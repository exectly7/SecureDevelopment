package com.example.dedus.order.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateIntakeRequest(
        @NotBlank @Size(max = 120) String model,
        @NotBlank @Size(max = 255) String description
) {
}
