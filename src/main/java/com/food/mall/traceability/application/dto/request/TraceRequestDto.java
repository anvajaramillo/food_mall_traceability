package com.food.mall.traceability.application.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.ZonedDateTime;

@Schema(description = "Cambio de estado de un pedido, enviado por food_mall_square")
public record TraceRequestDto(

        @Schema(example = "45")
        @NotNull(message = "El id del pedido es obligatorio")
        @Positive(message = "El id del pedido debe ser mayor a 0")
        Long orderId,

        @Schema(example = "3")
        @NotNull(message = "El id del restaurante es obligatorio")
        @Positive(message = "El id del restaurante debe ser mayor a 0")
        Long restaurantId,

        @Schema(example = "12")
        @NotNull(message = "El id del cliente es obligatorio")
        @Positive(message = "El id del cliente debe ser mayor a 0")
        Long clientId,

        @Schema(example = "2")
        @NotNull(message = "El id del propietario es obligatorio")
        @Positive(message = "El id del propietario debe ser mayor a 0")
        Long ownerId,

        // the chef of the order: null until an employee takes it (PENDING, or CANCELLED from PENDING)
        @Schema(example = "7")
        @Positive(message = "El id del empleado debe ser mayor a 0")
        Long employeeId,

        @Schema(example = "EN_PREPARACION")
        @NotNull(message = "El estado es obligatorio")
        @NotBlank(message = "El estado es obligatorio")
        String status,

        // creation date of the order, sent by food_mall_square in every call
        @Schema(example = "2026-12-11T15:00:00.000000000-05:00[America/Bogota]")
        @NotNull(message = "La fecha de creación del pedido es obligatoria")
        ZonedDateTime initAt,

        // only sent when the order reaches DELIVERED or CANCELLED
        @Schema(example = "2026-12-11T15:40:00.000000000-05:00[America/Bogota]")
        ZonedDateTime endAt
) {
}