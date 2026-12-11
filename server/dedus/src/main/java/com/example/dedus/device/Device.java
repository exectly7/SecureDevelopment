package com.example.dedus.device;

import jakarta.persistence.*;

@Entity
@Table(name = "device")
public class Device {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE)
    private int id;

    @Column(nullable = false, length = 120)
    private String model;

    protected Device() {
    }

    public Device(String model) {
        this.model = model;
    }

    public String getModel() {
        return model;
    }

    public void changeModel(String model) {
        this.model = model;
    }
}
