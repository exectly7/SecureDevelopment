package com.example.dedus.order.model;

import jakarta.persistence.*;

@Entity
@Table(name = "components")
public class Component {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE)
    private int id;

    private Long price; // Цена в рублях

    private String description;

    public int getId() {
        return id;
    }

    public RepairProposal.Item snapshot(int quantity) {
        return new RepairProposal.Item(id, description, price, quantity);
    }
}
