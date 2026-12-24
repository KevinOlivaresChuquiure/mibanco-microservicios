package com.mibanco.transferencias_service.exception;

public class TransferenciaNoEncontradaException extends RuntimeException {
    public TransferenciaNoEncontradaException(Long id) {
        super("No se encontró la transferencia " + id);
    }
}
