package com.mibanco.cuentas_service.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

import com.mibanco.cuentas_service.domain.Movimiento.TipoMovimiento;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record MovimientoRequest(
        @Schema(description = "Tipo de movimiento", example = "DEPOSITO")
        @NotNull(message = "El tipo de movimiento es obligatorio")
        TipoMovimiento tipo,

        @Schema(description = "Monto del movimiento", example = "150.00")
        @NotNull(message = "El monto es obligatorio")
        @Positive(message = "El monto debe ser mayor que cero")
        @DecimalMax(value = "50000", message = "El monto no puede superar 50 000 por operación")
        @Digits(integer = 17, fraction = 2, message = "El monto admite como máximo 2 decimales")
        BigDecimal monto) { }
