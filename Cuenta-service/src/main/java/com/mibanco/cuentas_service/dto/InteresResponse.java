package com.mibanco.cuentas_service.dto;

import java.math.BigDecimal;

import com.mibanco.cuentas_service.domain.Interes;

public record InteresResponse(String numero, BigDecimal saldo, BigDecimal tasa, BigDecimal interes) {

    public static InteresResponse desde(Interes interes) {
        return new InteresResponse(
                interes.numero(), interes.saldo(), interes.tasa(), interes.interes());
    }
}
