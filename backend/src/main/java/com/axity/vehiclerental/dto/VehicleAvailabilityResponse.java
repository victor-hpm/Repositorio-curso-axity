package com.axity.vehiclerental.dto;

import java.util.List;

public record VehicleAvailabilityResponse(
        long totalVehicles,
        long available,
        long rented,
        long maintenance,
        long outOfService,
        List<VehicleResponse> availableVehicles) {
}
