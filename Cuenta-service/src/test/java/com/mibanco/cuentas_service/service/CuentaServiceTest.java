package com.mibanco.cuentas_service.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import com.mibanco.cuentas_service.domain.Categoria;
import com.mibanco.cuentas_service.domain.Cuenta;
import com.mibanco.cuentas_service.exception.CuentaNoEncontradaException;
import com.mibanco.cuentas_service.exception.DatosInvalidosException;
import com.mibanco.cuentas_service.exception.SaldoInsuficienteException;
import com.mibanco.cuentas_service.interes.CalculadoraInteres;
import com.mibanco.cuentas_service.repository.CuentaRepository;
import com.mibanco.cuentas_service.domain.Rol;
import com.mibanco.cuentas_service.domain.Usuario;
import com.mibanco.cuentas_service.dto.UsuarioActual;
import com.mibanco.cuentas_service.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class CuentaServiceTest {

    private static final Usuario PROPIETARIO = new Usuario("ana", "hash", Rol.CLIENTE);

    private static final UsuarioActual ADMIN = new UsuarioActual("admin", true);
    private static final UsuarioActual CLIENTE = new UsuarioActual("ana", false);

    @Mock
    private CuentaRepository repository;

    @Mock
    private CalculadoraInteres calculadora;

    @Mock
    private UsuarioRepository usuarios;

    @Mock
    private ApplicationEventPublisher eventos;

    @InjectMocks
    private CuentaService service;

    @Test
    void buscarDevuelveLaCuentaCuandoExiste() {
        Cuenta cuenta = new Cuenta("Ana", "001", new BigDecimal("100"), PROPIETARIO);
        when(repository.findByNumero("001")).thenReturn(Optional.of(cuenta));

        assertSame(cuenta, service.buscar("001", ADMIN));
    }

    @Test
    void buscarLanzaExcepcionCuandoNoExiste() {
        when(repository.findByNumero("999")).thenReturn(Optional.empty());

        assertThrows(CuentaNoEncontradaException.class, () -> service.buscar("999", ADMIN));
    }

    @Test
    void unClienteSoloBuscaEntreSusCuentas() {
        when(repository.findByNumeroAndPropietarioUsername("001", "ana")).thenReturn(Optional.empty());

        assertThrows(CuentaNoEncontradaException.class, () -> service.buscar("001", CLIENTE));

        verify(repository, never()).findByNumero(any());
    }

    @Test
    void unClienteSoloListaSusCuentas() {
        Cuenta propia = new Cuenta("Ana", "001", new BigDecimal("100"), PROPIETARIO);
        when(repository.findByPropietarioUsername("ana")).thenReturn(List.of(propia));

        assertEquals(List.of(propia), service.listar(null, null, CLIENTE));

        verify(repository, never()).findAll();
    }

    @Test
    void retirarSinSaldoLanzaExcepcionYNoGuarda() {
        Cuenta cuenta = new Cuenta("Ana", "001", new BigDecimal("100"), PROPIETARIO);
        when(repository.findByNumero("001")).thenReturn(Optional.of(cuenta));

        assertThrows(SaldoInsuficienteException.class, () -> service.retirar("001", new BigDecimal("500"), ADMIN));

        verify(repository, never()).save(any());
        assertEquals(0, new BigDecimal("100").compareTo(cuenta.getSaldo()));
    }

    @Test
    void registrarMovimientoConTipoNuloLanzaDatosInvalidos() {
        assertThrows(DatosInvalidosException.class,
                () -> service.registrarMovimiento("001", null, new BigDecimal("50"), ADMIN));

        verifyNoInteractions(repository);
    }

    @Test
    void listarPorCategoriaDevuelveSoloLasDeEsaCategoria() {
        Cuenta premium = new Cuenta("Ana", "001", new BigDecimal("8000"), PROPIETARIO);
        Cuenta estandar = new Cuenta("Luis", "002", new BigDecimal("2000"), PROPIETARIO);
        Cuenta basica = new Cuenta("Eva", "003", new BigDecimal("100"), PROPIETARIO);
        when(repository.findAll()).thenReturn(List.of(premium, estandar, basica));

        List<Cuenta> resultado = service.listar(Categoria.PREMIUM, null, ADMIN);

        assertEquals(List.of(premium), resultado);
    }
}
