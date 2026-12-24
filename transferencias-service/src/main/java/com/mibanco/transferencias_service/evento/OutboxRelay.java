package com.mibanco.transferencias_service.evento;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.mibanco.transferencias_service.domain.OutboxEvento;
import com.mibanco.transferencias_service.repository.OutboxRepository;

@Component
public class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

    private final OutboxRepository outbox;
    private final KafkaTemplate<String, String> kafka;

    public OutboxRelay(OutboxRepository outbox, KafkaTemplate<String, String> kafka) {
        this.outbox = outbox;
        this.kafka = kafka;
    }

    @Scheduled(fixedDelay = 1000)       // cada segundo
    public void publicarPendientes() {
        for (OutboxEvento e : outbox.findTop50ByPublicadoEnIsNullOrderByIdAsc()) {
            try {
                kafka.send(e.getTopic(), e.getClave(), e.getPayload()).get();   // espera la confirmación de Kafka
                e.marcarPublicado();
                outbox.save(e);
            } catch (Exception ex) {
                log.warn("No se pudo publicar el evento {}: se reintentará", e.getId(), ex);
                return;                 // Kafka no responde: se reintenta en el siguiente ciclo
            }
        }
    }
}
