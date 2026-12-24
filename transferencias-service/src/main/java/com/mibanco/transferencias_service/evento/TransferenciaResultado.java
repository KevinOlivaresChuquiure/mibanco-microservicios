package com.mibanco.transferencias_service.evento;

public record TransferenciaResultado(Long transferenciaId, boolean exitosa, String motivo) { }
