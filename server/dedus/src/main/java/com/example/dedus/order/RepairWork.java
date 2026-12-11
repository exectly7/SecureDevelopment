package com.example.dedus.order;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(name = "repair_works")
public class RepairWork {

    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE)
    private int id;

    private Long price; // Цена в рублях.

    private String description;
}
