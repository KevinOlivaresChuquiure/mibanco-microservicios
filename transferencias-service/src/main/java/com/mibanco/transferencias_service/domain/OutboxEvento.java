package com.mibanco.transferencias_service.domain;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Evento pendiente de publicar en Kafka (patrón Outbox). */
@Entity
@Table(name = "outbox_eventos")
public class OutboxEvento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100) private String topic;
    @Column(nullable = false, length = 100) private String clave;
    @Column(nullable = false, columnDefinition = "text") private String payload;
    @Column(name = "creado_en", nullable = false) private LocalDateTime creadoEn = LocalDateTime.now();
    @Column(name = "publicado_en") private LocalDateTime publicadoEn;

    protected OutboxEvento() { }

    public OutboxEvento(String topic, String clave, String payload) {
        this.topic = topic;
        this.clave = clave;
        this.payload = payload;
    }

    public void marcarPublicado() { this.publicadoEn = LocalDateTime.now(); }

    public Long getId() { return id; }
    public String getTopic() { return topic; }
    public String getClave() { return clave; }
    public String getPayload() { return payload; }
    public LocalDateTime getPublicadoEn() { return publicadoEn; }
}
