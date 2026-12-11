package com.example.dedus.order;

import java.util.List;

public record RepairInfoRequest(
    List<Integer> repairWorksIds,
    List<Integer> componentsIds
) {
}
