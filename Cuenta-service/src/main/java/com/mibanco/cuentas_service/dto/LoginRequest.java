package com.mibanco.cuentas_service.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @Schema(description = "Nombre de usuario") @NotBlank String username,
        @Schema(description = "Contraseña", format = "password") @NotBlank String password) { }
