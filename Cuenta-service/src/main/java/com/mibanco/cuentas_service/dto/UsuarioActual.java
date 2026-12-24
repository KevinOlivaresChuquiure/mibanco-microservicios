package com.mibanco.cuentas_service.dto;

import org.springframework.security.core.Authentication;

/** Quién hace la petición, sin que el service dependa de HTTP ni de Spring Security. */
public record UsuarioActual(String username, boolean esAdmin) {

    public static UsuarioActual desde(Authentication auth) {
        boolean admin = auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        return new UsuarioActual(auth.getName(), admin);
    }
}
