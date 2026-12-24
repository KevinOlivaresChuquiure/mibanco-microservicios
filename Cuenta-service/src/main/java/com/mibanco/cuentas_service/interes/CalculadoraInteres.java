package com.mibanco.cuentas_service.interes;

import java.math.BigDecimal;
import java.math.RoundingMode;

import com.mibanco.cuentas_service.domain.Cuenta;

public interface CalculadoraInteres {

    /** Tasa aplicada a la cuenta (ej. 0.05 = 5 %). */
    BigDecimal tasa(Cuenta cuenta);

    /** Interés = saldo * tasa. */
    default BigDecimal calcular(Cuenta cuenta) {
        return cuenta.getSaldo().multiply(tasa(cuenta)).setScale(2, RoundingMode.HALF_UP);
    }
}
