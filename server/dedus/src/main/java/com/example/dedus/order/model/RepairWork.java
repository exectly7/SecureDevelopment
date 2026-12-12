package com.example.dedus.order.model;

import jakarta.persistence.*;

@Entity
@Table(name = "repair_works")
public class RepairWork {

    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE)
    private int id;

    private Long price; // Цена в рублях.

    private String description;

    public int getId() {
        return id;
    }

    public RepairProposal.Item snapshot(int quantity) {
        return new RepairProposal.Item(id, description, price, quantity);
    }
}
