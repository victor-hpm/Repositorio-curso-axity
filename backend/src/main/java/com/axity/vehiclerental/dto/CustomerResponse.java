package com.axity.vehiclerental.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record CustomerResponse(
        Long id,
        String fullName,
        String address,
        LocalDate birthDate,
        String phone,
        boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
