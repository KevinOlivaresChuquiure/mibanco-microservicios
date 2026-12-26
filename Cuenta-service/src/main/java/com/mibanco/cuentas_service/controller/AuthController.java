package com.mibanco.cuentas_service.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ProblemDetail;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mibanco.cuentas_service.dto.LoginRequest;
import com.mibanco.cuentas_service.dto.TokenResponse;
import com.mibanco.cuentas_service.service.TokenService;

import jakarta.validation.Valid;

@Tag(name = "Autenticación", description = "Inicio de sesión")
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final TokenService tokenService;

    public AuthController(AuthenticationManager authenticationManager, TokenService tokenService) {
        this.authenticationManager = authenticationManager;
        this.tokenService = tokenService;
    }

    // POST /api/v1/auth/login
    @Operation(summary = "Iniciar sesión",
               description = "Devuelve un JWT válido por 15 minutos.")
    @SecurityRequirements   // vacío: este endpoint no requiere token
    @ApiResponse(responseCode = "200", description = "Credenciales correctas", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Falta el usuario o la contraseña, o el cuerpo es ilegible",
            content = @Content(mediaType = "application/problem+json",
                               schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Credenciales incorrectas",
            content = @Content(mediaType = "application/problem+json",
                               schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        return new TokenResponse(tokenService.generar(auth), "Bearer", tokenService.expiraEnSegundos());
    }
}
