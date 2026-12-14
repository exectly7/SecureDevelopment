package com.example.dedus.order.request;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonCreator;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.util.List;

public record RepairInfoRequest(
    @JsonAlias("repairWorksIds") @NotNull List<@NotNull @Valid Item> repairWorks,
    @JsonAlias("componentsIds") @NotNull List<@NotNull @Valid Item> components,
    @NotBlank @Size(max = 2000) String diagnosis,
    @NotNull @Positive Integer estimatedDays,
    @PositiveOrZero Long totalPrice
) {
    public record Item(@Positive int id, @Positive int quantity) {
        // Раньше фронт передавал только ID каждой позиции.
        @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
        public static Item fromId(int id) {
            return new Item(id, 1);
        }
    }
}
