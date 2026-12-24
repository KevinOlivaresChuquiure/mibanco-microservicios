package com.mibanco.transferencias_service.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.mibanco.transferencias_service.exception.DatosInvalidosException;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "transferencias")
public class Transferencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20) private String origen;
    @Column(nullable = false, length = 20) private String destino;
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal monto;
    @Column(nullable = false, length = 50) private String usuario;   // quién la hizo (del token)

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoTransferencia estado = EstadoTransferencia.PENDIENTE;

    @Column(length = 255) private String motivoFallo;
    @Column(nullable = false) private LocalDateTime fecha = LocalDateTime.now();

    protected Transferencia() { }

    public Transferencia(String origen, String destino, BigDecimal monto, String usuario) {
        if (origen.equals(destino)) {
            throw new DatosInvalidosException("No se puede transferir a la misma cuenta");
        }
        this.origen = origen; this.destino = destino;
        this.monto = monto; this.usuario = usuario;
    }

    public void completar() { this.estado = EstadoTransferencia.COMPLETADA; }

    public void fallar(String motivo) {
        this.estado = EstadoTransferencia.FALLIDA;
        this.motivoFallo = motivo;
    }

    public Long getId() { return id; }
    public String getOrigen() { return origen; }
    public String getDestino() { return destino; }
    public BigDecimal getMonto() { return monto; }
    public String getUsuario() { return usuario; }
    public EstadoTransferencia getEstado() { return estado; }
    public String getMotivoFallo() { return motivoFallo; }
    public LocalDateTime getFecha() { return fecha; }
}
