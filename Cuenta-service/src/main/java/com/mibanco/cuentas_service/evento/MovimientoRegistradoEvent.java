package com.mibanco.cuentas_service.evento;

import java.math.BigDecimal;

import com.mibanco.cuentas_service.domain.Movimiento.TipoMovimiento;

public record MovimientoRegistradoEvent(
        String numeroCuenta,
        TipoMovimiento tipo,
        BigDecimal monto,
        String usuario) {
}
