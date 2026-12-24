package com.mibanco.cuentas_service.domain;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

@Embeddable
public record Movimiento(
        @Enumerated(EnumType.STRING) @Column(nullable = false) TipoMovimiento tipo,
        @Column(nullable = false, precision = 19, scale = 2) BigDecimal monto) {

    public enum TipoMovimiento {
        DEPOSITO, RETIRO
    }
}
