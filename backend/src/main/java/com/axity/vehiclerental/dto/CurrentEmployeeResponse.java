package com.axity.vehiclerental.dto;

public record CurrentEmployeeResponse(
        String username,
        Long employeeId,
        String fullName,
        String role) {
}
