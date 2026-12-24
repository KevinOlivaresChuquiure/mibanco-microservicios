package com.mibanco.cuentas_service.exception;

public class CuentaNoEncontradaException extends RuntimeException {
    public CuentaNoEncontradaException(String numero) {
        super("No se encontró la cuenta con número " + numero);
    }
}
