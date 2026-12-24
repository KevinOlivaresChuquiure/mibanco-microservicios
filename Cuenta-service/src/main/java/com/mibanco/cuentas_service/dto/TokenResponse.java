package com.mibanco.cuentas_service.dto;

public record TokenResponse(String token, String tipo, long expiraEnSegundos) { }
