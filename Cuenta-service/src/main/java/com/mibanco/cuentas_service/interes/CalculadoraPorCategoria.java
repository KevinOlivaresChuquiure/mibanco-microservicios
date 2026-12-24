package com.mibanco.cuentas_service.interes;

import java.math.BigDecimal;

import org.springframework.stereotype.Component;

import com.mibanco.cuentas_service.domain.Cuenta;

@Component
public class CalculadoraPorCategoria implements CalculadoraInteres {

    @Override
    public BigDecimal tasa(Cuenta cuenta) {
        return switch (cuenta.getCategoria()) {
            case PREMIUM -> new BigDecimal("0.06");
            case ESTANDAR -> new BigDecimal("0.03");
            case BASICA -> BigDecimal.ZERO;
        };
    }
}
