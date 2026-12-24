package com.mibanco.cuentas_service.interes;
import java.math.BigDecimal;

import org.springframework.context.annotation.Primary;
import java.math.BigDecimal;

import org.springframework.stereotype.Component;

import com.mibanco.cuentas_service.domain.Cuenta;
@Component
@Primary
public class CalculadoraTasaFija implements CalculadoraInteres {

    @Override
    public BigDecimal tasa(Cuenta cuenta) {
        return new BigDecimal("0.05");
    }
}
