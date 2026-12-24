package com.mibanco.cuentas_service.controller;

import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.mibanco.cuentas_service.config.SecurityConfig;
import com.mibanco.cuentas_service.domain.Cuenta;
import com.mibanco.cuentas_service.domain.Interes;
import com.mibanco.cuentas_service.domain.Movimiento.TipoMovimiento;
import com.mibanco.cuentas_service.exception.CuentaNoEncontradaException;
import com.mibanco.cuentas_service.exception.SaldoInsuficienteException;
import com.mibanco.cuentas_service.service.CuentaService;
import com.mibanco.cuentas_service.domain.Rol;
import com.mibanco.cuentas_service.domain.Usuario;
import com.mibanco.cuentas_service.config.JwtConfig;
import com.mibanco.cuentas_service.dto.UsuarioActual;
import org.springframework.security.core.userdetails.UserDetailsService;

// Solo carga la capa web: el controller, ManejadorGlobalErrores, Jackson, la validación y la seguridad.
// Cada test corre como CLIENTE salvo que indique otra cosa
@WebMvcTest(CuentaController.class)
@Import({ SecurityConfig.class, JwtConfig.class })
@WithMockUser(username = "ana", roles = "CLIENTE")
class CuentaControllerTest {

    private static final Usuario PROPIETARIO = new Usuario("ana", "hash", Rol.CLIENTE);

    private static final UsuarioActual CLIENTE = new UsuarioActual("ana", false);
    private static final UsuarioActual ADMIN = new UsuarioActual("admin", true);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CuentaService service;

    // Lo exige el AuthenticationManager de SecurityConfig
    @MockitoBean
    private UserDetailsService userDetailsService;

    @Test
    void abrirCuentaValidaDevuelve201ConLocationYJson() throws Exception {
        BigDecimal saldoInicial = new BigDecimal("1500.00");
        when(service.abrirCuenta("Ana", saldoInicial, CLIENTE))
                .thenReturn(new Cuenta("Ana", "001", saldoInicial, PROPIETARIO));

        mockMvc.perform(post("/api/v1/cuentas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titular": "Ana", "saldoInicial": 1500.00}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/v1/cuentas/001"))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.numero").value("001"))
                .andExpect(jsonPath("$.titular").value("Ana"))
                .andExpect(jsonPath("$.saldo").value(1500.00))
                .andExpect(jsonPath("$.categoria").value("ESTANDAR"));
    }

    @Test
    void abrirCuentaConVariosCamposInvalidosDevuelve400ConTodosLosErrores() throws Exception {
        mockMvc.perform(post("/api/v1/cuentas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titular": "   ", "saldoInicial": -10}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("urn:mibanco:error:campos-invalidos"))
                .andExpect(jsonPath("$.errores", aMapWithSize(2)))
                .andExpect(jsonPath("$.errores.titular").value("El titular es obligatorio"))
                .andExpect(jsonPath("$.errores.saldoInicial").value("El saldo inicial no puede ser negativo"));

        verifyNoInteractions(service);
    }

    @Test
    void buscarCuentaInexistenteDevuelve404ConProblemDetails() throws Exception {
        when(service.buscar("999", CLIENTE)).thenThrow(new CuentaNoEncontradaException("999"));

        mockMvc.perform(get("/api/v1/cuentas/999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("urn:mibanco:error:cuenta-no-encontrada"))
                .andExpect(jsonPath("$.title").value("Cuenta no encontrada"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("No se encontró la cuenta con número 999"));
    }

    @Test
    void movimientoConTipoDesconocidoDevuelve400ConLosValoresPermitidos() throws Exception {
        mockMvc.perform(post("/api/v1/cuentas/001/movimientos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tipo": "PRESTAMO", "monto": 100}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("urn:mibanco:error:peticion-ilegible"))
                .andExpect(jsonPath("$.detail", containsString("PRESTAMO")))
                .andExpect(jsonPath("$.detail", containsString("Valores permitidos")))
                .andExpect(jsonPath("$.detail", containsString("DEPOSITO")))
                .andExpect(jsonPath("$.detail", containsString("RETIRO")));

        verifyNoInteractions(service);
    }

    @Test
    void retiroSinSaldoSuficienteDevuelve422() throws Exception {
        BigDecimal monto = new BigDecimal("500");
        when(service.registrarMovimiento("001", TipoMovimiento.RETIRO, monto, CLIENTE))
                .thenThrow(new SaldoInsuficienteException(new BigDecimal("100"), monto));

        mockMvc.perform(post("/api/v1/cuentas/001/movimientos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tipo": "RETIRO", "monto": 500}
                                """))
                .andExpect(status().isUnprocessableContent())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("urn:mibanco:error:saldo-insuficiente"))
                .andExpect(jsonPath("$.detail").value("Saldo insuficiente: saldo disponible 100, monto solicitado 500"));
    }

    @Test
    @WithAnonymousUser
    void sinCredencialesDevuelve401ConProblemDetails() throws Exception {
        mockMvc.perform(get("/api/v1/cuentas/001"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer realm=\"cuentas-service\""))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("urn:mibanco:error:no-autenticado"));

        verifyNoInteractions(service);
    }

    @Test
    void tokenInvalidoDevuelve401() throws Exception {
        mockMvc.perform(get("/api/v1/cuentas/001").header("Authorization", "Bearer no-es-un-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.type").value("urn:mibanco:error:no-autenticado"));

        verifyNoInteractions(service);
    }

    @Test
    void clienteQueListaCuentasRecibe200ConSusCuentas() throws Exception {
        when(service.listar(null, null, CLIENTE))
                .thenReturn(List.of(new Cuenta("Ana", "001", new BigDecimal("1500.00"), PROPIETARIO)));

        mockMvc.perform(get("/api/v1/cuentas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].numero").value("001"));
    }

    // Lo bloquea @PreAuthorize en el controller
    @Test
    void clienteQueConsultaElInteresRecibe403() throws Exception {
        mockMvc.perform(get("/api/v1/cuentas/001/interes"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("urn:mibanco:error:acceso-denegado"));

        verifyNoInteractions(service);
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminQueListaTodasLasCuentasRecibe200() throws Exception {
        when(service.listar(null, null, ADMIN))
                .thenReturn(List.of(new Cuenta("Ana", "001", new BigDecimal("1500.00"), PROPIETARIO)));

        mockMvc.perform(get("/api/v1/cuentas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].numero").value("001"));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminQueConsultaElInteresRecibe200() throws Exception {
        when(service.calcularInteres("001", ADMIN)).thenReturn(new Interes(
                "001", new BigDecimal("1500.00"), new BigDecimal("0.02"), new BigDecimal("30.00")));

        mockMvc.perform(get("/api/v1/cuentas/001/interes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numero").value("001"))
                .andExpect(jsonPath("$.interes").value(30.00));
    }
}
