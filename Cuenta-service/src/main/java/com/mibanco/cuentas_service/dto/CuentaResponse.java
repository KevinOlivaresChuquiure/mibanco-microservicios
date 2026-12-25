package com.mibanco.cuentas_service.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.mibanco.cuentas_service.domain.Categoria;
import com.mibanco.cuentas_service.domain.Cuenta;

public record CuentaResponse(String numero, String titular, BigDecimal saldo,
                             Categoria categoria, LocalDateTime fechaApertura,
                             String moneda) {

    public static CuentaResponse desde(Cuenta cuenta) {
        return new CuentaResponse(cuenta.getNumero(), cuenta.getTitular(), cuenta.getSaldo(),
                cuenta.getCategoria(), cuenta.getFechaApertura(), "PEN");
    }
}
