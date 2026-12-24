package com.mibanco.transferencias_service.client;

import java.math.BigDecimal;

/** Lo que el dominio necesita de cuentas-service, sin saber cómo se le habla. */
public interface CuentasClient {
    void retirar(String numeroCuenta, BigDecimal monto);
    void abonar(String numeroCuenta, BigDecimal monto);
}
