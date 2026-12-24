package com.mibanco.cuentas_service.exception;

import java.math.BigDecimal;

public class SaldoInsuficienteException extends RuntimeException {
    public SaldoInsuficienteException(BigDecimal saldo, BigDecimal monto) {
        super("Saldo insuficiente: saldo disponible " + saldo.toPlainString() + ", monto solicitado " + monto.toPlainString());
    }
}
