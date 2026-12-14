package com.example.dedus.order.model;

import com.example.dedus.device.Device;
import com.example.dedus.user.User;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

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

    // Условия фиксируются при публикации, даже если позже изменится справочник.
    @Convert(converter = RepairProposalConverter.class)
    @Column(columnDefinition = "text")
    private RepairProposal proposal;

    private Long proposalVersion;

    @Enumerated(EnumType.STRING)
    private RepairDecision decision;

    @ElementCollection
    @CollectionTable(name = "order_photos", joinColumns = @JoinColumn(name = "order_id"))
    @OrderColumn(name = "position_index")
    @Column(name = "photo_id", nullable = false)
    private List<UUID> photos = new ArrayList<>();

    public List<UUID> getPhotos() {
        return List.copyOf(photos);
    }

    public void addPhoto(UUID id) {
        photos.add(id);
    }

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

    public void updateIntake(String model, String description) {
        device.changeModel(model);
        this.description = description;
    }

    public void changeClient(User client) {
        this.client = client;
    }

    public RepairProposal getProposal() {
        return proposal;
    }

    public Long getProposalVersion() {
        return proposalVersion;
    }

    public RepairDecision getDecision() {
        return decision;
    }

    public boolean publishProposal(Set<RepairWork> works, Set<Component> components, RepairProposal proposal) {
        if (proposal.equals(this.proposal)) {
            return false;
        }
        this.repairWorks = works;
        this.components = components;
        this.proposal = proposal;
        this.proposalVersion = proposalVersion == null ? 1L : proposalVersion + 1;
        this.repairStatus = RepairStatus.WAITING_FOR_CLIENT;
        return true;
    }

    public void recordDecision(RepairDecision decision) {
        this.decision = decision;
        this.repairStatus = decision == RepairDecision.ACCEPT
                ? RepairStatus.REPAIRING : RepairStatus.CANCELLED;
    }

    public void cancel() {
        this.repairStatus = RepairStatus.CANCELLED;
    }

    public void completeRepair() {
        this.repairStatus = RepairStatus.READY;
    }
}
