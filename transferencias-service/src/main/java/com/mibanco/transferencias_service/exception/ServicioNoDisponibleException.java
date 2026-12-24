package com.mibanco.transferencias_service.exception;

/** cuentas-service no está disponible (caído, timeout o circuito abierto). Se traduce a 503. */
public class ServicioNoDisponibleException extends RuntimeException {

    public ServicioNoDisponibleException(String mensaje) {
        super(mensaje);
    }
}
