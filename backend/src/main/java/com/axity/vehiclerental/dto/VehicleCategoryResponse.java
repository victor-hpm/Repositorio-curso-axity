package com.axity.vehiclerental.dto;

import java.time.LocalDateTime;

public record VehicleCategoryResponse(
        Long id,
        String name,
        String description,
        boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
