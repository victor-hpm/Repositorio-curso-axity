package com.axity.vehiclerental.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record RentalReturnRequest(
        @NotNull(message = "La fecha real de devolución es obligatoria")
        LocalDate actualReturnDate,

        @NotBlank(message = "La condición final es obligatoria")
        @Size(max = 2000, message = "La condición final no puede superar 2000 caracteres")
        String finalCondition,

        @Size(max = 2000, message = "Las observaciones no pueden superar 2000 caracteres")
        String returnObservations,

        boolean hasIssues) {
}
