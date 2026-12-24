package com.mibanco.cuentas_service.domain;

import java.math.BigDecimal;

public record Interes(String numero, BigDecimal saldo, BigDecimal tasa, BigDecimal interes) { }
