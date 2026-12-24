package com.mibanco.transferencias_service.client;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.circuitbreaker.CircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.mibanco.transferencias_service.exception.CuentaDestinoInvalidaException;
import com.mibanco.transferencias_service.exception.CuentaNoEncontradaException;
import com.mibanco.transferencias_service.exception.SaldoInsuficienteException;
import com.mibanco.transferencias_service.exception.ServicioNoDisponibleException;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;

@Component
public class CuentasRestClientAdapter implements CuentasClient {

    private static final Logger log = LoggerFactory.getLogger(CuentasRestClientAdapter.class);

    private final RestClient restClient;
    private final CircuitBreaker circuitBreaker;

    public CuentasRestClientAdapter(@Value("${cuentas.url}") String cuentasUrl,
                                    CircuitBreakerFactory<?, ?> circuitBreakerFactory) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));   // tiempo máximo para conectar
        factory.setReadTimeout(Duration.ofSeconds(5));      // tiempo máximo para la respuesta

        this.restClient = RestClient.builder()
                .baseUrl(cuentasUrl)
                .requestFactory(factory)
                .build();
        this.circuitBreaker = circuitBreakerFactory.create("cuentas");
    }

    @Override
    public void retirar(String numero, BigDecimal monto) {
        // Sin reintentos: un timeout no garantiza que el retiro no se haya hecho
        String token = tokenActual();   // se captura aquí, en el hilo de la petición
        circuitBreaker.run(() -> {
            restClient.post()
                .uri("/api/v1/cuentas/{numero}/movimientos", numero)
                .headers(h -> { if (token != null) h.setBearerAuth(token); })
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("tipo", "RETIRO", "monto", monto))
                .retrieve()
                .onStatus(s -> s.value() == 404, (req, res) -> {
                    throw new CuentaNoEncontradaException(numero);
                })
                .onStatus(s -> s.value() == 422, (req, res) -> {
                    throw new SaldoInsuficienteException(numero);
                })
                .toBodilessEntity();
            return null;
        }, this::fallback);
    }

    @Override
    public void abonar(String numero, BigDecimal monto) {
        String token = tokenActual();
        circuitBreaker.run(() -> {
            restClient.post()
                .uri("/api/v1/cuentas/{numero}/abonos", numero)
                .headers(h -> { if (token != null) h.setBearerAuth(token); })
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("monto", monto))
                .retrieve()
                .onStatus(s -> s.value() == 404, (req, res) -> {
                    throw new CuentaDestinoInvalidaException(numero);
                })
                .toBodilessEntity();
            return null;
        }, this::fallback);
    }

    private Void fallback(Throwable original) {
        // La llamada puede correr en otro hilo: la excepción real llega envuelta en ExecutionException
        Throwable error = original;
        while ((error instanceof java.util.concurrent.ExecutionException
                || error instanceof java.util.concurrent.CompletionException) && error.getCause() != null) {
            error = error.getCause();
        }
        if (!(error instanceof CallNotPermittedException)) {
            log.warn("Fallo llamando a cuentas-service", error);
        }
        // 1. Los errores de NEGOCIO (404, 422) no son fallos del servicio: se propagan tal cual
        if (error instanceof CuentaNoEncontradaException
                || error instanceof SaldoInsuficienteException
                || error instanceof CuentaDestinoInvalidaException) {
            throw (RuntimeException) error;
        }
        // 2. El circuito está ABIERTO: ni siquiera se intentó llamar
        if (error instanceof CallNotPermittedException) {
            throw new ServicioNoDisponibleException(
                    "El servicio de cuentas no está disponible (circuito abierto). Intente más tarde.");
        }
        // 3. Cualquier otro fallo técnico (caído, timeout...)
        throw new ServicioNoDisponibleException(
                "El servicio de cuentas no está disponible, intente más tarde");
    }

    // JWT del usuario actual. Debe leerse en el hilo de la petición: el circuit breaker
    // puede ejecutar la llamada en otro hilo, donde el SecurityContext está vacío.
    private static String tokenActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth instanceof JwtAuthenticationToken jwtAuth ? jwtAuth.getToken().getTokenValue() : null;
    }
}
