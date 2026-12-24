package com.mibanco.cuentas_service.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record AbrirCuentaRequest(
        @NotBlank(message = "El titular es obligatorio")
        String titular,

        @NotNull(message = "El saldo inicial es obligatorio")
        @PositiveOrZero(message = "El saldo inicial no puede ser negativo")
        @Digits(integer = 17, fraction = 2, message = "El saldo inicial admite como máximo 2 decimales")
        BigDecimal saldoInicial) { }
