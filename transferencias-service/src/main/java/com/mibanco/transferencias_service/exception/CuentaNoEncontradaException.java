package com.mibanco.transferencias_service.exception;

public class CuentaNoEncontradaException extends RuntimeException {
    public CuentaNoEncontradaException(String numero) {
        super("No se encontró la cuenta de origen " + numero);
    }
}
