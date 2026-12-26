package com.mibanco.cuentas_service.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

import com.mibanco.cuentas_service.domain.Movimiento;
import java.math.BigDecimal;

import com.mibanco.cuentas_service.domain.Movimiento.TipoMovimiento;

public record MovimientoResponse(
        @Schema(description = "Tipo de movimiento", example = "DEPOSITO")
        TipoMovimiento tipo,
        @Schema(description = "Monto del movimiento", example = "150.00")
        BigDecimal monto) {

    public static MovimientoResponse desde(Movimiento movimiento) {
        return new MovimientoResponse(movimiento.tipo(), movimiento.monto());
    }
}
