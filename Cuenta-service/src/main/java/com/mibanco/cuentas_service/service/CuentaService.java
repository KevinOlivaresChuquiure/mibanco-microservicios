package com.mibanco.cuentas_service.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mibanco.cuentas_service.domain.Categoria;
import com.mibanco.cuentas_service.domain.Cuenta;
import com.mibanco.cuentas_service.domain.Interes;
import com.mibanco.cuentas_service.domain.Movimiento;
import com.mibanco.cuentas_service.domain.Movimiento.TipoMovimiento;
import com.mibanco.cuentas_service.evento.MovimientoRegistradoEvent;
import com.mibanco.cuentas_service.exception.CuentaNoEncontradaException;
import com.mibanco.cuentas_service.exception.DatosInvalidosException;
import com.mibanco.cuentas_service.interes.CalculadoraInteres;
import com.mibanco.cuentas_service.repository.CuentaRepository;
import java.util.Optional;
import com.mibanco.cuentas_service.domain.Usuario;
import com.mibanco.cuentas_service.dto.UsuarioActual;
import com.mibanco.cuentas_service.repository.UsuarioRepository;

@Service
public class CuentaService {

    private final CuentaRepository repository;
    private final CalculadoraInteres calculadora;
    private final UsuarioRepository usuarios;
    private final ApplicationEventPublisher eventos;

    public CuentaService(CuentaRepository repository, CalculadoraInteres calculadora,
                         UsuarioRepository usuarios, ApplicationEventPublisher eventos) {
        this.eventos = eventos;
        this.repository = repository;
        this.usuarios = usuarios;
        this.calculadora = calculadora;
    }

    @Transactional
    public Cuenta abrirCuenta(String titular, BigDecimal saldoInicial, UsuarioActual usuario) {
        Usuario propietario = usuarios.findByUsername(usuario.username())
                .orElseThrow(() -> new IllegalStateException("No existe el usuario " + usuario.username()));
        Cuenta cuenta = new Cuenta(titular, generarNumero(), saldoInicial, propietario);
        return repository.save(cuenta);
    }

    @Transactional(readOnly = true)
    public Cuenta buscar(String numero, UsuarioActual usuario) {
        // Para un CLIENTE, una cuenta ajena y una inexistente son lo mismo: mismo 404
        Optional<Cuenta> cuenta = usuario.esAdmin()
                ? repository.findByNumero(numero)
                : repository.findByNumeroAndPropietarioUsername(numero, usuario.username());
        return cuenta.orElseThrow(() -> new CuentaNoEncontradaException(numero));
    }

    /** El ADMIN ve todas; el CLIENTE solo las suyas. Cada filtro es opcional: si es null, no se aplica. */
    @Transactional(readOnly = true)
    public List<Cuenta> listar(Categoria categoria, BigDecimal saldoMinimo, UsuarioActual usuario) {
        List<Cuenta> cuentas;
        if (usuario.esAdmin()) {
            cuentas = saldoMinimo == null
                    ? repository.findAll()
                    : repository.findBySaldoGreaterThanEqual(saldoMinimo);
        } else {
            cuentas = saldoMinimo == null
                    ? repository.findByPropietarioUsername(usuario.username())
                    : repository.findByPropietarioUsernameAndSaldoGreaterThanEqual(usuario.username(), saldoMinimo);
        }
        return cuentas.stream()
                .filter(c -> categoria == null || c.getCategoria() == categoria)
                .toList();
    }

    @Transactional
    public Movimiento registrarMovimiento(String numero, TipoMovimiento tipo, BigDecimal monto,
                                          UsuarioActual usuario) {
        if (tipo == null) {
            throw new DatosInvalidosException("El tipo de movimiento es obligatorio");
        }
        return switch (tipo) {
            case DEPOSITO -> depositar(numero, monto, usuario);
            case RETIRO -> retirar(numero, monto, usuario);
        };
    }

    @Transactional
    public Movimiento depositar(String numero, BigDecimal monto, UsuarioActual usuario) {
        Cuenta cuenta = buscar(numero, usuario);
        Movimiento movimiento = cuenta.depositar(monto);
        repository.save(cuenta);
        eventos.publishEvent(new MovimientoRegistradoEvent(
                numero, TipoMovimiento.DEPOSITO, monto, usuario.username()));
        return movimiento;
    }

    @Transactional
    public Movimiento retirar(String numero, BigDecimal monto, UsuarioActual usuario) {
        Cuenta cuenta = buscar(numero, usuario);
        Movimiento movimiento = cuenta.retirar(monto);
        repository.save(cuenta);
        eventos.publishEvent(new MovimientoRegistradoEvent(
                numero, TipoMovimiento.RETIRO, monto, usuario.username()));
        return movimiento;
    }

    /**
     * Abono de terceros: acredita en cualquier cuenta existente, sin exigir ser su dueño
     * (como en una transferencia real, basta con conocer el número). Solo suma saldo.
     */
    @Transactional
    public Movimiento abonar(String numero, BigDecimal monto, UsuarioActual origen) {
        Cuenta cuenta = repository.findByNumero(numero)   // SIN filtrar por dueño
                .orElseThrow(() -> new CuentaNoEncontradaException(numero));
        Movimiento movimiento = cuenta.depositar(monto);
        repository.save(cuenta);
        eventos.publishEvent(new MovimientoRegistradoEvent(
                numero, TipoMovimiento.DEPOSITO, monto, origen.username()));
        return movimiento;
    }

    @Transactional(readOnly = true)
    public Interes calcularInteres(String numero, UsuarioActual usuario) {
        Cuenta cuenta = buscar(numero, usuario);
        return new Interes(cuenta.getNumero(), cuenta.getSaldo(),
                calculadora.tasa(cuenta), calculadora.calcular(cuenta));
    }

    /** Si tipo es null, devuelve todos. */
    @Transactional(readOnly = true)
    public List<Movimiento> movimientos(String numero, TipoMovimiento tipo, UsuarioActual usuario) {
        return buscar(numero, usuario).getHistorial().stream()
                .filter(m -> tipo == null || m.tipo() == tipo)
                .toList();
    }

    /** Siguiente número libre a partir de las cuentas guardadas: 001, 002, ... */
    private String generarNumero() {
        long secuencia = repository.count();
        String numero;
        do {
            numero = String.format("%03d", ++secuencia);
        } while (repository.existsByNumero(numero));
        return numero;
    }
}
