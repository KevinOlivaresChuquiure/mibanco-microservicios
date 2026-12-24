package com.mibanco.transferencias_service.evento;

import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.mibanco.transferencias_service.domain.EstadoTransferencia;
import com.mibanco.transferencias_service.domain.Transferencia;
import com.mibanco.transferencias_service.repository.TransferenciaRepository;

import tools.jackson.databind.json.JsonMapper;

@Component
public class ResultadoListener {

    private static final Logger log = LoggerFactory.getLogger(ResultadoListener.class);

    private final TransferenciaRepository transferencias;
    private final JsonMapper json;
    private final MeterRegistry metricas;

    public ResultadoListener(TransferenciaRepository transferencias, JsonMapper json, MeterRegistry metricas) {
        this.transferencias = transferencias;
        this.json = json;
        this.metricas = metricas;
    }

    @KafkaListener(topics = "transferencias.resultados", groupId = "transferencias-service")
    @Transactional
    public void recibir(String mensaje) {
        TransferenciaResultado r = json.readValue(mensaje, TransferenciaResultado.class);
        Transferencia t = transferencias.findById(r.transferenciaId()).orElseThrow();

        if (t.getEstado() != EstadoTransferencia.PENDIENTE) {
            return;                       // ya estaba resuelta: mensaje duplicado, se ignora
        }
        if (r.exitosa()) t.completar(); else t.fallar(r.motivo());
        metricas.counter("transferencias.finalizadas", "estado", t.getEstado().name()).increment();
        log.info("Transferencia {} finalizada con estado {}", t.getId(), t.getEstado());
    }
}
