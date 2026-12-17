package com.axity.vehiclerental.dto;

import com.axity.vehiclerental.entity.VehicleStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record VehicleRequest(
        @NotNull(message = "La categoría es obligatoria")
        Long categoryId,

        @NotBlank(message = "La marca es obligatoria")
        @Size(max = 80, message = "La marca no puede superar 80 caracteres")
        String brand,

        @NotBlank(message = "El modelo es obligatorio")
        @Size(max = 80, message = "El modelo no puede superar 80 caracteres")
        String model,

        @NotNull(message = "El año es obligatorio")
        @Min(value = 1950, message = "El año debe ser 1950 o posterior")
        @Max(value = 2100, message = "El año no puede superar 2100")
        Integer modelYear,

        @NotBlank(message = "Las placas son obligatorias")
        @Pattern(regexp = "^[A-Za-z0-9\\-]{3,20}$",
                message = "Las placas solo pueden contener letras, números y guiones")
        String licensePlate,

        @Size(max = 50, message = "El color no puede superar 50 caracteres")
        String color,

        @NotNull(message = "La tarifa diaria es obligatoria")
        @DecimalMin(value = "0.01", message = "La tarifa diaria debe ser mayor que cero")
        @Digits(integer = 10, fraction = 2,
                message = "La tarifa diaria admite hasta 2 decimales")
        BigDecimal dailyRate,

        VehicleStatus status,

        @Size(max = 2000, message = "Las notas no pueden superar 2000 caracteres")
        String conditionNotes) {
}
