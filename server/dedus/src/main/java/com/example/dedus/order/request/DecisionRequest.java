package com.example.dedus.order.request;

import com.example.dedus.order.model.RepairDecision;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record DecisionRequest(@NotNull RepairDecision decision,
                              @NotNull @Positive Long proposalVersion) {
}
