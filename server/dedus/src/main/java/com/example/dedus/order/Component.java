package com.example.dedus.order;

import jakarta.persistence.*;

@Entity
@Table(name = "components")
public class Component {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE)
    private int id;

    private Long price; // Цена в рублях

    private String description;
}
