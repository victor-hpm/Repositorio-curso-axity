package com.axity.vehiclerental.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record RentalCreateRequest(
        @NotNull(message = "El cliente es obligatorio")
        Long customerId,

        @NotNull(message = "El vehículo es obligatorio")
        Long vehicleId,

        @NotNull(message = "La fecha de inicio es obligatoria")
        LocalDate startDate,

        @NotNull(message = "La fecha planeada de devolución es obligatoria")
        LocalDate plannedEndDate,

        @NotBlank(message = "La condición inicial es obligatoria")
        @Size(max = 2000, message = "La condición inicial no puede superar 2000 caracteres")
        String initialCondition) {
}
