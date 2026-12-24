package com.mibanco.cuentas_service.evento;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import com.mibanco.cuentas_service.service.EjecutorTransferencias;

import tools.jackson.databind.json.JsonMapper;

/** Recibe las solicitudes, las ejecuta y publica el resultado. */
@Component
public class SolicitudesListener {

    private static final Logger log = LoggerFactory.getLogger(SolicitudesListener.class);

    private final EjecutorTransferencias ejecutor;
    private final KafkaTemplate<String, String> kafka;
    private final JsonMapper json;

    public SolicitudesListener(EjecutorTransferencias ejecutor, KafkaTemplate<String, String> kafka, JsonMapper json) {
        this.ejecutor = ejecutor;
        this.kafka = kafka;
        this.json = json;
    }

    // Sin @Transactional: ejecutar() ya confirma el movimiento. Si falla la publicación,
    // Kafka reentrega el mensaje y ejecutar() devuelve el mismo resultado sin mover dinero.
    @KafkaListener(topics = "transferencias.solicitadas", groupId = "cuentas-service")
    public void recibir(String mensaje) throws Exception {
        TransferenciaSolicitada solicitud = json.readValue(mensaje, TransferenciaSolicitada.class);
        TransferenciaResultado resultado = ejecutor.ejecutar(solicitud);
        log.info("Transferencia {} ejecutada: exitosa={}", solicitud.transferenciaId(), resultado.exitosa());
        kafka.send("transferencias.resultados",
                   solicitud.transferenciaId().toString(),
                   json.writeValueAsString(resultado)).get();
    }
}
