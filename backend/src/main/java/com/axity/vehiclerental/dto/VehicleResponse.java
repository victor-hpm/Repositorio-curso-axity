package com.axity.vehiclerental.dto;

import com.axity.vehiclerental.entity.VehicleStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record VehicleResponse(
        Long id,
        Long categoryId,
        String categoryName,
        String brand,
        String model,
        Integer modelYear,
        String licensePlate,
        String color,
        BigDecimal dailyRate,
        VehicleStatus status,
        String conditionNotes,
        boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
