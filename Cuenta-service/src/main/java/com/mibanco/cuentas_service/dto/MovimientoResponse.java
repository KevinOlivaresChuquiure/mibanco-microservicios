package com.mibanco.cuentas_service.dto;

import java.math.BigDecimal;

import com.mibanco.cuentas_service.domain.Movimiento;
import java.math.BigDecimal;

import com.mibanco.cuentas_service.domain.Movimiento.TipoMovimiento;

public record MovimientoResponse(TipoMovimiento tipo, BigDecimal monto) {

    public static MovimientoResponse desde(Movimiento movimiento) {
        return new MovimientoResponse(movimiento.tipo(), movimiento.monto());
    }
}
