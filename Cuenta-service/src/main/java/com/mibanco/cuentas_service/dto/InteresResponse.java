package com.mibanco.cuentas_service.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

import com.mibanco.cuentas_service.domain.Interes;

public record InteresResponse(
        @Schema(description = "Número de cuenta", example = "001")
        String numero,
        @Schema(description = "Saldo usado para el cálculo", example = "1000.00")
        BigDecimal saldo,
        @Schema(description = "Tasa aplicada")
        BigDecimal tasa,
        @Schema(description = "Interés calculado")
        BigDecimal interes) {

    public static InteresResponse desde(Interes interes) {
        return new InteresResponse(
                interes.numero(), interes.saldo(), interes.tasa(), interes.interes());
    }
}
