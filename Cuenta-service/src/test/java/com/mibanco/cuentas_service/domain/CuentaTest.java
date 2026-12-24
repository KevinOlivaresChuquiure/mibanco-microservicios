package com.mibanco.cuentas_service.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.mibanco.cuentas_service.domain.Movimiento.TipoMovimiento;
import com.mibanco.cuentas_service.exception.DatosInvalidosException;
import com.mibanco.cuentas_service.exception.SaldoInsuficienteException;

class CuentaTest {

    private static final Usuario PROPIETARIO = new Usuario("ana", "hash", Rol.CLIENTE);

    private Cuenta cuenta;

    private static BigDecimal bd(String valor) {
        return new BigDecimal(valor);
    }

    private static void assertSaldo(String esperado, Cuenta c) {
        assertEquals(0, bd(esperado).compareTo(c.getSaldo()),
                "saldo esperado " + esperado + " pero fue " + c.getSaldo());
    }

    @BeforeEach
    void setUp() {
        cuenta = new Cuenta("Ana Pérez", "001", bd("1000"), PROPIETARIO);
    }

    // ---------- depositar ----------

    @Test
    void depositarMontoValidoAumentaSaldoYRegistraMovimiento() {
        Movimiento mov = cuenta.depositar(bd("250"));

        assertSaldo("1250", cuenta);
        assertEquals(1, cuenta.getHistorial().size());
        assertEquals(new Movimiento(TipoMovimiento.DEPOSITO, bd("250")), mov);
        assertEquals(mov, cuenta.getHistorial().get(0));
    }

    @ParameterizedTest
    @ValueSource(strings = { "0", "-1", "-500.5" })
    void depositarCeroOMontoNegativoLanzaExcepcion(String monto) {
        assertThrows(DatosInvalidosException.class, () -> cuenta.depositar(bd(monto)));
        assertSaldo("1000", cuenta);
        assertTrue(cuenta.getHistorial().isEmpty());
    }

    @Test
    void depositarCeroPuntoUnoYCeroPuntoDosDaExactamenteCeroPuntoTres() {
        Cuenta c = new Cuenta("Luis", "002", BigDecimal.ZERO, PROPIETARIO);
        c.depositar(bd("0.1"));
        c.depositar(bd("0.2"));

        assertEquals(0, bd("0.3").compareTo(c.getSaldo())); // exacto, sin tolerancia
    }

    // ---------- retirar ----------

    @Test
    void retirarMontoValidoDisminuyeSaldo() {
        Movimiento mov = cuenta.retirar(bd("400"));

        assertSaldo("600", cuenta);
        assertEquals(new Movimiento(TipoMovimiento.RETIRO, bd("400")), mov);
        assertEquals(1, cuenta.getHistorial().size());
    }

    @Test
    void retirarMasDelSaldoLanzaExcepcionSinCambiarSaldoNiRegistrarMovimiento() {
        assertThrows(SaldoInsuficienteException.class, () -> cuenta.retirar(bd("1000.01")));

        assertSaldo("1000", cuenta);
        assertTrue(cuenta.getHistorial().isEmpty());
    }

    @Test
    void retirarExactamenteElSaldoEsValido() {
        cuenta.retirar(bd("1000"));

        assertSaldo("0", cuenta);
    }

    @ParameterizedTest
    @ValueSource(strings = { "0", "-10" })
    void retirarCeroOMontoNegativoLanzaExcepcion(String monto) {
        assertThrows(DatosInvalidosException.class, () -> cuenta.retirar(bd(monto)));
        assertTrue(cuenta.getHistorial().isEmpty());
    }

    // ---------- construcción ----------

    @ParameterizedTest
    @ValueSource(strings = { "", "   " })
    void crearCuentaConTitularVacioLanzaExcepcion(String titular) {
        assertThrows(DatosInvalidosException.class, () -> new Cuenta(titular, "002", bd("100"), PROPIETARIO));
    }

    @Test
    void crearCuentaConTitularNuloLanzaExcepcion() {
        assertThrows(DatosInvalidosException.class, () -> new Cuenta(null, "002", bd("100"), PROPIETARIO));
    }

    @Test
    void crearCuentaConSaldoNegativoLanzaExcepcion() {
        assertThrows(DatosInvalidosException.class, () -> new Cuenta("Luis", "002", bd("-0.01"), PROPIETARIO));
    }

    @Test
    void crearCuentaConSaldoCeroEsValido() {
        Cuenta c = new Cuenta("Luis", "002", BigDecimal.ZERO, PROPIETARIO);

        assertSaldo("0", c);
    }

    // ---------- historial ----------

    @Test
    void getHistorialDevuelveListaNoModificable() {
        cuenta.depositar(bd("100"));
        List<Movimiento> historial = cuenta.getHistorial();

        assertThrows(UnsupportedOperationException.class,
                () -> historial.add(new Movimiento(TipoMovimiento.DEPOSITO, BigDecimal.ONE)));
        assertThrows(UnsupportedOperationException.class, historial::clear);
        assertEquals(1, cuenta.getHistorial().size());
    }

    // ---------- categoría (bordes) ----------

    @ParameterizedTest(name = "saldo {0} -> {1}")
    @CsvSource({
            "0,       BASICA",
            "999.99,  BASICA",
            "1000,    ESTANDAR",
            "4999.99, ESTANDAR",
            "5000,    PREMIUM",
            "100000,  PREMIUM"
    })
    void categoriaSegunSaldo(String saldo, Categoria esperada) {
        Cuenta c = new Cuenta("Titular", "003", bd(saldo), PROPIETARIO);

        assertEquals(esperada, c.getCategoria());
    }
}
