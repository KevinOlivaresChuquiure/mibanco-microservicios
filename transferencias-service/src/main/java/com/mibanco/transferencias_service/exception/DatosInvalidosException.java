package com.mibanco.transferencias_service.exception;

public class DatosInvalidosException extends IllegalArgumentException {
    public DatosInvalidosException(String mensaje) {
        super(mensaje);
    }
}
