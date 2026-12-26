package com.mibanco.cuentas_service.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.mibanco.cuentas_service.domain.Categoria;
import com.mibanco.cuentas_service.domain.Cuenta;

public record CuentaResponse(
        @Schema(description = "Número de cuenta", example = "001")
        String numero,
        @Schema(description = "Nombre del titular", example = "Kevin Olivares")
        String titular,
        @Schema(description = "Saldo disponible", example = "1000.00")
        BigDecimal saldo,
        @Schema(description = "Se calcula a partir del saldo", example = "ESTANDAR")
        Categoria categoria,
        @Schema(description = "Fecha y hora de apertura")
        LocalDateTime fechaApertura,
        @Schema(description = "Código de la moneda", example = "PEN")
        String moneda) {

    public static CuentaResponse desde(Cuenta cuenta) {
        return new CuentaResponse(cuenta.getNumero(), cuenta.getTitular(), cuenta.getSaldo(),
                cuenta.getCategoria(), cuenta.getFechaApertura(), "PEN");
    }
}
