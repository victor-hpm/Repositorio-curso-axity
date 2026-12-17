package com.axity.vehiclerental.dto;

public record LoginResponse(
        String accessToken,
        String tokenType,
        long expiresInSeconds,
        EmployeeSummary employee) {

    public record EmployeeSummary(
            Long id,
            String username,
            String fullName,
            String role) {
    }
}
