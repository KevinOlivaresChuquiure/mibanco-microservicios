package com.mibanco.cuentas_service.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.mibanco.cuentas_service.domain.Movimiento.TipoMovimiento;
import com.mibanco.cuentas_service.exception.DatosInvalidosException;
import com.mibanco.cuentas_service.exception.SaldoInsuficienteException;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

@Entity
@Table(name = "cuentas")
public class Cuenta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String titular;

    @Column(nullable = false, unique = true, updatable = false)
    private String numero;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal saldo;

    @Column(name = "fecha_apertura", nullable = false, updatable = false)
    private LocalDateTime fechaApertura = LocalDateTime.now();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario propietario;

    @ElementCollection
    @CollectionTable(name = "movimientos", joinColumns = @JoinColumn(name = "cuenta_id"))
    @OrderColumn(name = "posicion")
    private List<Movimiento> historial = new ArrayList<>();

    /** Requerido por JPA. */
    protected Cuenta() {
    }

    public Cuenta(String titular, String numero, BigDecimal saldo, Usuario propietario) {
        if (titular == null || titular.isBlank()) {
            throw new DatosInvalidosException("El titular no puede ser nulo ni vacío");
        }
        if (numero == null || numero.isBlank()) {
            throw new DatosInvalidosException("El número no puede ser nulo ni vacío");
        }
        if (saldo == null || saldo.signum() < 0) {
            throw new DatosInvalidosException("El saldo inicial no puede ser negativo");
        }
        this.titular = titular;
        this.numero = numero;
        this.saldo = saldo;
        this.propietario = propietario;
    }

    public Long getId() {
        return id;
    }

    public BigDecimal getSaldo() {
        return saldo;
    }

    public String getTitular() {
        return titular;
    }

    public String getNumero() {
        return numero;
    }

    public LocalDateTime getFechaApertura() {
        return fechaApertura;
    }

    public Usuario getPropietario() {
        return propietario;
    }

    public List<Movimiento> getHistorial() {
        return List.copyOf(historial);
    }

    public Movimiento depositar(BigDecimal monto) {
        if (monto == null || monto.signum() <= 0) {
            throw new DatosInvalidosException("El monto a depositar debe ser mayor que cero");
        }
        saldo = saldo.add(monto);
        return registrar(new Movimiento(TipoMovimiento.DEPOSITO, monto));
    }

    public Movimiento retirar(BigDecimal monto) {
        if (monto == null || monto.signum() <= 0) {
            throw new DatosInvalidosException("El monto a retirar debe ser mayor que cero");
        }
        if (monto.compareTo(saldo) > 0) {
            throw new SaldoInsuficienteException(saldo, monto);
        }
        saldo = saldo.subtract(monto);
        return registrar(new Movimiento(TipoMovimiento.RETIRO, monto));
    }

    public BigDecimal totalDepositado() {
        return total(TipoMovimiento.DEPOSITO);
    }

    public BigDecimal totalRetirado() {
        return total(TipoMovimiento.RETIRO);
    }

    public Categoria getCategoria() {
        if (saldo.compareTo(new BigDecimal("5000")) >= 0) {
            return Categoria.PREMIUM;
        } else if (saldo.compareTo(new BigDecimal("1000")) >= 0) {
            return Categoria.ESTANDAR;
        }
        return Categoria.BASICA;
    }

    private Movimiento registrar(Movimiento movimiento) {
        historial.add(movimiento);
        return movimiento;
    }

    private BigDecimal total(TipoMovimiento tipo) {
        return historial.stream()
                .filter(m -> m.tipo() == tipo)
                .map(Movimiento::monto)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
