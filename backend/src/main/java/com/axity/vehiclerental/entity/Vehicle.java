package com.axity.vehiclerental.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "vehicles")
public class Vehicle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private VehicleCategory category;

    @Column(nullable = false, length = 80)
    private String brand;

    @Column(nullable = false, length = 80)
    private String model;

    @Column(name = "model_year", nullable = false)
    private Integer modelYear;

    @Column(name = "license_plate", nullable = false, unique = true, length = 20)
    private String licensePlate;

    @Column(length = 50)
    private String color;

    @Column(name = "daily_rate", nullable = false, precision = 12, scale = 2)
    private BigDecimal dailyRate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private VehicleStatus status = VehicleStatus.AVAILABLE;

    @Column(name = "condition_notes", columnDefinition = "TEXT")
    private String conditionNotes;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected Vehicle() {
    }

    public Vehicle(VehicleCategory category, String brand, String model,
                   Integer modelYear, String licensePlate, String color,
                   BigDecimal dailyRate, VehicleStatus status,
                   String conditionNotes) {
        this.category = category;
        this.brand = brand;
        this.model = model;
        this.modelYear = modelYear;
        this.licensePlate = licensePlate;
        this.color = color;
        this.dailyRate = dailyRate;
        this.status = status;
        this.conditionNotes = conditionNotes;
    }

    public void update(VehicleCategory category, String brand, String model,
                       Integer modelYear, String licensePlate, String color,
                       BigDecimal dailyRate, VehicleStatus status,
                       String conditionNotes) {
        this.category = category;
        this.brand = brand;
        this.model = model;
        this.modelYear = modelYear;
        this.licensePlate = licensePlate;
        this.color = color;
        this.dailyRate = dailyRate;
        this.status = status;
        this.conditionNotes = conditionNotes;
    }

    public void deactivate() {
        this.active = false;
    }

    public void markRented(String conditionNotes) {
        this.status = VehicleStatus.RENTED;
        this.conditionNotes = conditionNotes;
    }

    public void markReturned(boolean hasIssues, String conditionNotes) {
        this.status = hasIssues
                ? VehicleStatus.MAINTENANCE
                : VehicleStatus.AVAILABLE;
        this.conditionNotes = conditionNotes;
    }

    public void markAvailable() {
        this.status = VehicleStatus.AVAILABLE;
    }

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public VehicleCategory getCategory() { return category; }
    public String getBrand() { return brand; }
    public String getModel() { return model; }
    public Integer getModelYear() { return modelYear; }
    public String getLicensePlate() { return licensePlate; }
    public String getColor() { return color; }
    public BigDecimal getDailyRate() { return dailyRate; }
    public VehicleStatus getStatus() { return status; }
    public String getConditionNotes() { return conditionNotes; }
    public boolean isActive() { return active; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
