package com.mibanco.transferencias_service.exception;

public class CuentaDestinoInvalidaException extends RuntimeException {
    public CuentaDestinoInvalidaException(String numero) {
        super("La cuenta de destino " + numero + " no existe");
    }
}
