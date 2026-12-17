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
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "rentals")
public class Rental {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "planned_end_date", nullable = false)
    private LocalDate plannedEndDate;

    @Column(name = "actual_return_date")
    private LocalDate actualReturnDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RentalStatus status = RentalStatus.ACTIVE;

    @Column(name = "initial_condition", nullable = false, columnDefinition = "TEXT")
    private String initialCondition;

    @Column(name = "final_condition", columnDefinition = "TEXT")
    private String finalCondition;

    @Column(name = "return_observations", columnDefinition = "TEXT")
    private String returnObservations;

    @Column(name = "applied_daily_rate", nullable = false, precision = 12, scale = 2)
    private BigDecimal appliedDailyRate;

    @Column(name = "billed_days", nullable = false)
    private int billedDays;

    @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected Rental() {
    }

    public Rental(Customer customer, Vehicle vehicle, Employee employee,
                  LocalDate startDate, LocalDate plannedEndDate,
                  String initialCondition, BigDecimal appliedDailyRate,
                  int billedDays, BigDecimal totalAmount) {
        this.customer = customer;
        this.vehicle = vehicle;
        this.employee = employee;
        this.startDate = startDate;
        this.plannedEndDate = plannedEndDate;
        this.initialCondition = initialCondition;
        this.appliedDailyRate = appliedDailyRate;
        this.billedDays = billedDays;
        this.totalAmount = totalAmount;
        this.status = RentalStatus.ACTIVE;
    }

    public void registerReturn(LocalDate actualReturnDate, String finalCondition,
                               String returnObservations, int billedDays,
                               BigDecimal totalAmount) {
        this.actualReturnDate = actualReturnDate;
        this.finalCondition = finalCondition;
        this.returnObservations = returnObservations;
        this.billedDays = billedDays;
        this.totalAmount = totalAmount;
        this.status = RentalStatus.RETURNED;
    }

    public void cancel() {
        this.status = RentalStatus.CANCELLED;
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
    public Customer getCustomer() { return customer; }
    public Vehicle getVehicle() { return vehicle; }
    public Employee getEmployee() { return employee; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getPlannedEndDate() { return plannedEndDate; }
    public LocalDate getActualReturnDate() { return actualReturnDate; }
    public RentalStatus getStatus() { return status; }
    public String getInitialCondition() { return initialCondition; }
    public String getFinalCondition() { return finalCondition; }
    public String getReturnObservations() { return returnObservations; }
    public BigDecimal getAppliedDailyRate() { return appliedDailyRate; }
    public int getBilledDays() { return billedDays; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
