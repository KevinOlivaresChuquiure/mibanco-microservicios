package com.mibanco.transferencias_service.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record TransferenciaRequest(
        @NotBlank(message = "La cuenta de origen es obligatoria")
        @Size(max = 20, message = "La cuenta de origen admite como máximo 20 caracteres")
        String origen,

        @NotBlank(message = "La cuenta de destino es obligatoria")
        @Size(max = 20, message = "La cuenta de destino admite como máximo 20 caracteres")
        String destino,

        @NotNull(message = "El monto es obligatorio")
        @Positive(message = "El monto debe ser mayor que cero")
        @DecimalMax(value = "50000", message = "El monto no puede superar 50 000 por operación")
        @Digits(integer = 17, fraction = 2, message = "El monto admite como máximo 2 decimales")
        BigDecimal monto) { }
