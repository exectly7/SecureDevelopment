package com.example.dedus.order;

import com.example.dedus.device.Device;
import com.example.dedus.user.User;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.Set;

@Entity
@Table(name = "repair_orders")
public class RepairOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE)
    private int id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private User client;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "device_id", nullable = false)
    private Device device;

    @NotNull
    @Column(name = "repair_status", nullable = false)
    @Enumerated(value = EnumType.STRING)
    private RepairStatus repairStatus;

    @Column(name = "description")
    private String description;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @ManyToMany(fetch = FetchType.LAZY)
    private Set<RepairWork> repairWorks;

    @ManyToMany(fetch = FetchType.LAZY)
    private Set<Component> components;

    protected RepairOrder() {
    }

    public RepairOrder(User client, Device device, String description) {
        this.client = client;
        this.device = device;
        this.description = description;
        this.repairStatus = RepairStatus.DIAGNOSING;
        this.createdAt = Instant.now();
    }

    public int getId() {
        return id;
    }

    public User getClient() {
        return client;
    }

    public Device getDevice() {
        return device;
    }

    public RepairStatus getRepairStatus() {
        return repairStatus;
    }

    public String getDescription() {
        return description;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    void updateIntake(String model, String description) {
        device.changeModel(model);
        this.description = description;
    }

    void changeClient(User client) {
        this.client = client;
    }

    void setRepairWorks(Set<RepairWork> repairWorks) {
        this.repairWorks = repairWorks;
    }

    void setComponents(Set<Component> components) {
        this.components = components;
    }

    void finishDiagnosis() {
        this.repairStatus = RepairStatus.WAITING_FOR_CLIENT;
    }
}
