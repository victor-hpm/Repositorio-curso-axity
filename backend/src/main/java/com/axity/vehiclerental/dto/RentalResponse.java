package com.axity.vehiclerental.dto;

import com.axity.vehiclerental.entity.RentalStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record RentalResponse(
        Long id,
        Long customerId,
        String customerName,
        Long vehicleId,
        String vehicleDescription,
        String licensePlate,
        Long employeeId,
        String employeeName,
        LocalDate startDate,
        LocalDate plannedEndDate,
        LocalDate actualReturnDate,
        RentalStatus status,
        String initialCondition,
        String finalCondition,
        String returnObservations,
        BigDecimal appliedDailyRate,
        int billedDays,
        BigDecimal totalAmount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
