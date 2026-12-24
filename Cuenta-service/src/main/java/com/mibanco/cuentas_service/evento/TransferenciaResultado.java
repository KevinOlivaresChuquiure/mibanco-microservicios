package com.mibanco.cuentas_service.evento;

public record TransferenciaResultado(Long transferenciaId, boolean exitosa, String motivo) { }
