package com.mibanco.cuentas_service.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record TokenResponse(
        @Schema(description = "JWT que se envía en la cabecera Authorization")
        String token,
        @Schema(description = "Tipo de token", example = "Bearer")
        String tipo,
        @Schema(description = "Segundos de validez del token")
        long expiraEnSegundos) { }
