package com.mibanco.transferencias_service.service;

import java.math.BigDecimal;
import java.util.List;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mibanco.transferencias_service.domain.OutboxEvento;
import com.mibanco.transferencias_service.domain.Transferencia;
import com.mibanco.transferencias_service.evento.TransferenciaSolicitada;
import com.mibanco.transferencias_service.exception.TransferenciaNoEncontradaException;
import com.mibanco.transferencias_service.repository.OutboxRepository;
import com.mibanco.transferencias_service.repository.TransferenciaRepository;

import tools.jackson.databind.json.JsonMapper;

@Service
public class TransferenciaService {

    private static final Logger log = LoggerFactory.getLogger(TransferenciaService.class);

    private final TransferenciaRepository repository;
    private final OutboxRepository outbox;
    private final JsonMapper json;
    private final Counter solicitadas;

    public TransferenciaService(TransferenciaRepository repository, OutboxRepository outbox, JsonMapper json,
                                MeterRegistry metricas) {
        this.repository = repository;
        this.outbox = outbox;
        this.json = json;
        this.solicitadas = metricas.counter("transferencias.solicitadas");
    }

    @Transactional       // la transferencia y el evento se guardan JUNTOS
    public Transferencia solicitar(String origen, String destino, BigDecimal monto, String usuario) {
        Transferencia t = repository.save(new Transferencia(origen, destino, monto, usuario));

        TransferenciaSolicitada evento =
                new TransferenciaSolicitada(t.getId(), origen, destino, monto, usuario);
        outbox.save(new OutboxEvento("transferencias.solicitadas",
                                     t.getId().toString(),          // la clave
                                     json.writeValueAsString(evento)));
        solicitadas.increment();
        log.info("Transferencia {} solicitada: {} → {} por {}", t.getId(), origen, destino, monto);
        return t;
    }

    public Transferencia buscar(Long id, String usuario) {
        return repository.findByIdAndUsuario(id, usuario)
                .orElseThrow(() -> new TransferenciaNoEncontradaException(id));
    }

    public List<Transferencia> listar(String usuario) {
        return repository.findByUsuarioOrderByFechaDesc(usuario);
    }
}
