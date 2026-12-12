package com.example.dedus.order.model;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

public record RepairProposal(
        String diagnosis,
        Integer estimatedDays,
        List<Item> repairWorks,
        List<Item> components,
        long totalPrice
) {
    public record Item(int id, String description, Long price, Integer quantity) {
        public Item {
            // В ранее сохранённых предложениях каждая позиция встречалась один раз.
            if (quantity == null) {
                quantity = 1;
            }
            if (quantity < 1) {
                throw new IllegalArgumentException("Invalid item quantity");
            }
            if (price == null || price < 0) {
                throw new IllegalArgumentException("Invalid item price");
            }
        }

        long subtotal() {
            return Math.multiplyExact(price, quantity.longValue());
        }
    }

    public static RepairProposal snapshot(String diagnosis, Integer estimatedDays,
                                          List<Item> works, List<Item> components, Long totalPrice) {
        var byId = Comparator.comparingInt(Item::id);
        long minimum = Stream.concat(works.stream(), components.stream())
                .mapToLong(Item::subtotal)
                .reduce(0L, Math::addExact);
        if (totalPrice != null && totalPrice < minimum) {
            throw new IllegalArgumentException("Total price below item sum");
        }
        return new RepairProposal(diagnosis, estimatedDays,
                works.stream().sorted(byId).toList(), components.stream().sorted(byId).toList(),
                totalPrice == null ? minimum : totalPrice);
    }
}
