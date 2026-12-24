package com.mibanco.cuentas_service.exception;

public class CuentaDuplicadaException extends RuntimeException {
    public CuentaDuplicadaException(String numero) {
        super("Ya existe una cuenta con el número " + numero);
    }
}
