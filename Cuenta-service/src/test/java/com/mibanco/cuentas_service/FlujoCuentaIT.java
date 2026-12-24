package com.mibanco.cuentas_service;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import com.jayway.jsonpath.JsonPath;

// Carga la aplicación completa contra MySQL en Docker. No es @Transactional a propósito:
// cada petición confirma o revierte su propia transacción, como en producción
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class FlujoCuentaIT {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void loginCorrectoDevuelve200ConUnToken() throws Exception {
        login("cliente", "cliente123")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.expiraEnSegundos").value(900));
    }

    @Test
    void loginConPasswordIncorrectaDevuelve401() throws Exception {
        login("cliente", "incorrecta")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.type").value("urn:mibanco:error:no-autenticado"));
    }

    // Un cliente se cambia el rol a ADMIN dentro del token: la firma deja de coincidir
    @Test
    void peticionConTokenAlteradoDevuelve401() throws Exception {
        String[] partes = token("cliente", "cliente123").split("[.]");
        String claims = new String(Base64.getUrlDecoder().decode(partes[1]), StandardCharsets.UTF_8);
        String falsificados = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(claims.replace("CLIENTE", "ADMIN").getBytes(StandardCharsets.UTF_8));
        String alterado = partes[0] + "." + falsificados + "." + partes[2];

        mockMvc.perform(get("/api/v1/cuentas").header("Authorization", "Bearer " + alterado))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.type").value("urn:mibanco:error:no-autenticado"));
    }

    // El test más importante: si alguien rompe la protección contra el IDOR, falla aquí
    @Test
    void unClienteQueConsultaLaCuentaDeOtroRecibe404() throws Exception {
        String cuenta = abrirCuenta("Ana", "1000.00"); // la abre "cliente"
        RequestPostProcessor luis = bearer("luis", "luis123");

        mockMvc.perform(get(cuenta).with(luis))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("urn:mibanco:error:cuenta-no-encontrada"));
        mockMvc.perform(get(cuenta + "/movimientos").with(luis))
                .andExpect(status().isNotFound());
        mockMvc.perform(post(cuenta + "/movimientos").with(luis)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tipo": "RETIRO", "monto": 100}
                                """))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/cuentas").with(luis))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // El dueño y el admin sí la ven, y el saldo no cambió
        mockMvc.perform(get(cuenta).with(cliente()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saldo").value(1000.00));
        mockMvc.perform(get(cuenta).with(bearer("admin", "admin123")))
                .andExpect(status().isOk());
    }

    @Test
    void retiroSinSaldoSuficienteNoModificaNada() throws Exception {
        String cuenta = abrirCuenta("Luis", "100.00");

        registrarMovimiento(cuenta, "RETIRO", "500.00")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.type").value("urn:mibanco:error:saldo-insuficiente"));

        mockMvc.perform(get(cuenta).with(cliente()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saldo").value(100.00));
        mockMvc.perform(get(cuenta + "/movimientos").with(cliente()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void abrirDepositarRetirarYConsultarLosRetiros() throws Exception {
        String cuenta = abrirCuenta("Ana", "1000.00");

        registrarMovimiento(cuenta, "DEPOSITO", "500.00")
                .andExpect(status().isCreated());
        registrarMovimiento(cuenta, "RETIRO", "200.00")
                .andExpect(status().isCreated());

        mockMvc.perform(get(cuenta + "/movimientos").with(cliente()).param("tipo", "RETIRO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].tipo").value("RETIRO"))
                .andExpect(jsonPath("$[0].monto").value(200.00));
        mockMvc.perform(get(cuenta).with(cliente()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saldo").value(1300.00));
    }

    // La trampa del proxy: registrarMovimiento() llama a depositar() con una llamada interna (this),
    // que no pasa por el proxy de Spring, así que el @Transactional de depositar() no se aplica.
    // Si registrarMovimiento() no fuera transaccional, el depósito no se confirmaría y el GET
    // seguiría viendo el saldo antiguo. Este test, sin @Transactional, lo demuestra de extremo a extremo.
    @Test
    void depositoPorPostMovimientosSePersisteYLoVeUnGetPosterior() throws Exception {
        String cuenta = abrirCuenta("Ana", "1000.00");

        registrarMovimiento(cuenta, "DEPOSITO", "250.00")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("DEPOSITO"))
                .andExpect(jsonPath("$.monto").value(250.00));

        // Petición nueva = transacción y sesión nuevas: solo ve lo que realmente se confirmó
        mockMvc.perform(get(cuenta).with(cliente()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saldo").value(1250.00));
        mockMvc.perform(get(cuenta + "/movimientos").with(cliente()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].tipo").value("DEPOSITO"));
    }

    private RequestPostProcessor cliente() throws Exception {
        return bearer("cliente", "cliente123");
    }

    /** Hace login de verdad y pone el token en la cabecera Authorization. */
    private RequestPostProcessor bearer(String username, String password) throws Exception {
        String token = token(username, password);
        return request -> {
            request.addHeader("Authorization", "Bearer " + token);
            return request;
        };
    }

    private String token(String username, String password) throws Exception {
        String respuesta = login(username, password)
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(respuesta, "$.token");
    }

    private ResultActions login(String username, String password) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"username": "%s", "password": "%s"}
                        """.formatted(username, password)));
    }

    /** Abre una cuenta y devuelve su URL, tomada de la cabecera Location. */
    private String abrirCuenta(String titular, String saldoInicial) throws Exception {
        return mockMvc.perform(post("/api/v1/cuentas")
                        .with(cliente())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titular": "%s", "saldoInicial": %s}
                                """.formatted(titular, saldoInicial)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getHeader("Location");
    }

    private ResultActions registrarMovimiento(String cuenta, String tipo, String monto) throws Exception {
        return mockMvc.perform(post(cuenta + "/movimientos")
                .with(cliente())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"tipo": "%s", "monto": %s}
                        """.formatted(tipo, monto)));
    }
}
