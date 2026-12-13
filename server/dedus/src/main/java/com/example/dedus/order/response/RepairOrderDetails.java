package com.example.dedus.order.response;

import com.example.dedus.order.model.RepairDecision;
import com.example.dedus.order.model.RepairOrder;
import com.example.dedus.order.model.RepairProposal;
import com.fasterxml.jackson.annotation.JsonUnwrapped;

public record RepairOrderDetails(
        @JsonUnwrapped RepairOrderResponse order,
        RepairProposal proposal,
        Long proposalVersion,
        RepairDecision decision
) {
    public static RepairOrderDetails from(RepairOrder order) {
        return new RepairOrderDetails(RepairOrderResponse.from(order), order.getProposal(),
                order.getProposalVersion(), order.getDecision());
    }
}
