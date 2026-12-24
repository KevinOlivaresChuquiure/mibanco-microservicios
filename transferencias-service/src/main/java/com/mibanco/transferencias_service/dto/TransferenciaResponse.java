package com.mibanco.transferencias_service.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.mibanco.transferencias_service.domain.EstadoTransferencia;
import com.mibanco.transferencias_service.domain.Transferencia;

public record TransferenciaResponse(Long id, String origen, String destino, BigDecimal monto,
                                    EstadoTransferencia estado, String motivoFallo, LocalDateTime fecha) {

    public static TransferenciaResponse desde(Transferencia t) {
        return new TransferenciaResponse(t.getId(), t.getOrigen(), t.getDestino(), t.getMonto(),
                t.getEstado(), t.getMotivoFallo(), t.getFecha());
    }
}
