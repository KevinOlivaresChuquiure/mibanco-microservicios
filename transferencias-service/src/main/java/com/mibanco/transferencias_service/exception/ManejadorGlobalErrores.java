package com.mibanco.transferencias_service.exception;

import java.net.URI;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.InvalidFormatException;

/**
 * Único lugar donde las excepciones se traducen a respuestas HTTP.
 * Hereda de ResponseEntityExceptionHandler para que los errores propios de Spring
 * (JSON mal formado, ruta inexistente, método no permitido...) conserven su código
 * y no terminen en el handler genérico de 500.
 */
@RestControllerAdvice
public class ManejadorGlobalErrores extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ManejadorGlobalErrores.class);

    // 400: fallos de @Valid, con un mapa campo -> mensaje
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        Map<String, String> errores = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            // Si un campo incumple varias reglas, se juntan sus mensajes
            errores.merge(error.getField(), error.getDefaultMessage(), (a, b) -> a + "; " + b);
        }
        ProblemDetail problema = problema(HttpStatus.BAD_REQUEST,
                "campos-invalidos", "Campos inválidos", "La petición tiene campos inválidos");
        problema.setProperty("errores", errores);
        return handleExceptionInternal(ex, problema, headers, HttpStatus.BAD_REQUEST, request);
    }

    // 400: el cuerpo no se pudo leer (JSON mal formado, valor fuera de un enum, tipo incorrecto)
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        String detalle = "El cuerpo de la petición falta o no es un JSON válido";
        if (ex.getCause() instanceof InvalidFormatException causa) {
            String campo = causa.getPath().stream()
                    .map(JacksonException.Reference::getPropertyName)
                    .filter(Objects::nonNull)
                    .collect(Collectors.joining("."));
            detalle = "Valor no válido para el campo '" + campo + "': " + causa.getValue();
            if (causa.getTargetType().isEnum()) {
                detalle += ". Valores permitidos: " + Arrays.stream(causa.getTargetType().getEnumConstants())
                        .map(Object::toString)
                        .collect(Collectors.joining(", "));
            }
        }
        ProblemDetail problema = problema(HttpStatus.BAD_REQUEST,
                "peticion-ilegible", "Petición ilegible", detalle);
        return handleExceptionInternal(ex, problema, headers, HttpStatus.BAD_REQUEST, request);
    }

    // 400
    @ExceptionHandler(DatosInvalidosException.class)
    public ProblemDetail datosInvalidos(DatosInvalidosException ex) {
        return problema(HttpStatus.BAD_REQUEST,
                "datos-invalidos", "Datos inválidos", ex.getMessage());
    }

    // 401: sin credenciales o incorrectas. El mensaje no revela si el usuario existe
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ProblemDetail> noAutenticado(AuthenticationException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer realm=\"transferencias-service\"")
                .body(problema(HttpStatus.UNAUTHORIZED,
                        "no-autenticado", "No autenticado", "Se requieren credenciales válidas"));
    }

    // 403: autenticado, pero sin el rol necesario (reglas de la URL o @PreAuthorize)
    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail accesoDenegado(AccessDeniedException ex) {
        return problema(HttpStatus.FORBIDDEN,
                "acceso-denegado", "Acceso denegado", "No tiene permisos para realizar esta operación");
    }

    // 404: la cuenta de origen no existe o no es del usuario
    @ExceptionHandler(CuentaNoEncontradaException.class)
    public ProblemDetail cuentaNoEncontrada(CuentaNoEncontradaException ex) {
        return problema(HttpStatus.NOT_FOUND,
                "cuenta-no-encontrada", "Cuenta no encontrada", ex.getMessage());
    }

    // 404: no existe o es de otro usuario
    @ExceptionHandler(TransferenciaNoEncontradaException.class)
    public ProblemDetail transferenciaNoEncontrada(TransferenciaNoEncontradaException ex) {
        return problema(HttpStatus.NOT_FOUND,
                "transferencia-no-encontrada", "Transferencia no encontrada", ex.getMessage());
    }

    // 422
    @ExceptionHandler(CuentaDestinoInvalidaException.class)
    public ProblemDetail cuentaDestinoInvalida(CuentaDestinoInvalidaException ex) {
        return problema(HttpStatus.UNPROCESSABLE_CONTENT,
                "cuenta-destino-invalida", "Cuenta de destino inválida", ex.getMessage());
    }

    // 422
    @ExceptionHandler(SaldoInsuficienteException.class)
    public ProblemDetail saldoInsuficiente(SaldoInsuficienteException ex) {
        return problema(HttpStatus.UNPROCESSABLE_CONTENT,
                "saldo-insuficiente", "Saldo insuficiente", ex.getMessage());
    }

    // 503: cuentas-service caído, sin responder a tiempo o con el circuito abierto
    @ExceptionHandler(ServicioNoDisponibleException.class)
    public ProblemDetail servicioNoDisponible(ServicioNoDisponibleException ex) {
        log.error("cuentas-service no disponible: {}", ex.getMessage());
        return problema(HttpStatus.SERVICE_UNAVAILABLE,
                "servicio-no-disponible", "Servicio no disponible", ex.getMessage());
    }

    // 503: red de seguridad por si un ResourceAccessException llega sin pasar por el circuit breaker
    @ExceptionHandler(ResourceAccessException.class)
    public ProblemDetail cuentasNoDisponible(ResourceAccessException ex) {
        log.error("cuentas-service no disponible", ex);
        return problema(HttpStatus.SERVICE_UNAVAILABLE,
                "servicio-no-disponible", "Servicio no disponible",
                "El servicio de cuentas no está disponible, intente más tarde");
    }

    // 409: el mensaje original revela detalles de la base de datos, así que solo va al log
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail integridadDeDatos(DataIntegrityViolationException ex) {
        log.warn("Violación de integridad de datos", ex);
        return problema(HttpStatus.CONFLICT,
                "conflicto-de-datos", "Conflicto de datos", "La operación entra en conflicto con los datos existentes");
    }

    // 500: cualquier otro error; el cliente no ve detalles internos
    @ExceptionHandler(Exception.class)
    public ProblemDetail errorInesperado(Exception ex) {
        log.error("Error no controlado", ex);
        return problema(HttpStatus.INTERNAL_SERVER_ERROR,
                "error-interno", "Error interno", "Ocurrió un error interno");
    }

    /** El type es un identificador estable del error; no apunta a una página web. */
    private static ProblemDetail problema(HttpStatus status, String tipo, String titulo, String detalle) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalle);
        problema.setType(URI.create("urn:mibanco:error:" + tipo));
        problema.setTitle(titulo);
        return problema;
    }
}
