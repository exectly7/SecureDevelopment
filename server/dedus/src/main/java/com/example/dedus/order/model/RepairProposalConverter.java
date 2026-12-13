package com.example.dedus.order.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import tools.jackson.databind.ObjectMapper;

@Converter
public class RepairProposalConverter implements AttributeConverter<RepairProposal, String> {
    private static final ObjectMapper JSON = new ObjectMapper();

    @Override
    public String convertToDatabaseColumn(RepairProposal proposal) {
        return proposal == null ? null : JSON.writeValueAsString(proposal);
    }

    @Override
    public RepairProposal convertToEntityAttribute(String value) {
        return value == null ? null : JSON.readValue(value, RepairProposal.class);
    }
}
