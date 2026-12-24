package com.mibanco.cuentas_service.domain;

import java.time.LocalDateTime;

import com.mibanco.cuentas_service.evento.TransferenciaResultado;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Recuerda qué transferencias ya se ejecutaron, para no mover el dinero dos veces. */
@Entity
@Table(name = "transferencias_procesadas")
public class TransferenciaProcesada {

    @Id
    @Column(name = "transferencia_id")
    private Long transferenciaId;

    @Column(nullable = false) private boolean exitosa;
    @Column(length = 255) private String motivo;
    @Column(name = "procesada_en", nullable = false) private LocalDateTime procesadaEn = LocalDateTime.now();

    protected TransferenciaProcesada() { }

    public TransferenciaProcesada(Long transferenciaId, boolean exitosa, String motivo) {
        this.transferenciaId = transferenciaId;
        this.exitosa = exitosa;
        this.motivo = motivo;
    }

    public TransferenciaResultado aResultado() {
        return new TransferenciaResultado(transferenciaId, exitosa, motivo);
    }
}
