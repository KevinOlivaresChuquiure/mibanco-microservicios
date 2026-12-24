package com.mibanco.transferencias_service.exception;

public class SaldoInsuficienteException extends RuntimeException {
    public SaldoInsuficienteException(String numero) {
        super("Saldo insuficiente en la cuenta " + numero);
    }
}
