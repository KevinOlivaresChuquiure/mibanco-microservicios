package com.mibanco.cuentas_service.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ProblemDetail;
import io.swagger.v3.oas.annotations.Parameter;
import java.math.BigDecimal;
import java.net.URI;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.mibanco.cuentas_service.domain.Categoria;
import com.mibanco.cuentas_service.domain.Cuenta;
import com.mibanco.cuentas_service.domain.Movimiento.TipoMovimiento;
import com.mibanco.cuentas_service.dto.AbonoRequest;
import com.mibanco.cuentas_service.dto.AbrirCuentaRequest;
import com.mibanco.cuentas_service.dto.CuentaResponse;
import com.mibanco.cuentas_service.dto.InteresResponse;
import com.mibanco.cuentas_service.dto.MovimientoRequest;
import com.mibanco.cuentas_service.dto.MovimientoResponse;
import com.mibanco.cuentas_service.service.CuentaService;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import com.mibanco.cuentas_service.dto.UsuarioActual;

@Tag(name = "Cuentas", description = "Apertura, consulta y movimientos de cuentas")
@ApiResponse(responseCode = "401", description = "Falta el token o no es válido",
        content = @Content(mediaType = "application/problem+json",
                           schema = @Schema(implementation = ProblemDetail.class)))
@RestController
@RequestMapping("/api/v1/cuentas")
public class CuentaController {

    private final CuentaService service;

    public CuentaController(CuentaService service) {
        this.service = service;
    }

    // POST /api/v1/cuentas
    @Operation(summary = "Abrir una cuenta",
               description = "La cuenta queda a nombre del usuario del token.")
    @ApiResponse(responseCode = "201", description = "Cuenta creada; la cabecera Location indica su URL", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Campos inválidos o cuerpo ilegible",
            content = @Content(mediaType = "application/problem+json",
                               schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Conflicto con los datos existentes",
            content = @Content(mediaType = "application/problem+json",
                               schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping
    public ResponseEntity<CuentaResponse> abrir(@Valid @RequestBody AbrirCuentaRequest request,
                                                Authentication auth) {
        Cuenta cuenta = service.abrirCuenta(
                request.titular(), request.saldoInicial(), UsuarioActual.desde(auth));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{numero}")
                .buildAndExpand(cuenta.getNumero())
                .toUri();
        return ResponseEntity.created(location).body(CuentaResponse.desde(cuenta));
    }

    // GET /api/v1/cuentas/001
    @Operation(summary = "Consultar una cuenta",
               description = "Un CLIENTE solo puede consultar sus propias cuentas; un ADMIN, cualquiera.")
    @ApiResponse(responseCode = "200", description = "La cuenta existe y el usuario puede verla", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "La cuenta no existe o no pertenece al usuario",
            content = @Content(mediaType = "application/problem+json",
                               schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/{numero}")
    public CuentaResponse buscar(@Parameter(description = "Número de cuenta", example = "001") @PathVariable String numero, Authentication auth) {
        return CuentaResponse.desde(service.buscar(numero, UsuarioActual.desde(auth)));
    }

    // GET /api/v1/cuentas?categoria=PREMIUM
    // GET /api/v1/cuentas?saldoMinimo=5000
    @Operation(summary = "Listar cuentas",
               description = "Un CLIENTE ve solo sus cuentas; un ADMIN, todas. Los filtros son opcionales.")
    @ApiResponse(responseCode = "200", description = "Lista de cuentas; vacía si ninguna cumple los filtros", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Valor de filtro no válido",
            content = @Content(mediaType = "application/problem+json",
                               schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping
    public List<CuentaResponse> listar(
            @Parameter(description = "Filtra por categoría") @RequestParam(required = false) Categoria categoria,
            @Parameter(description = "Solo cuentas con este saldo o más", example = "5000") @RequestParam(required = false) BigDecimal saldoMinimo,
            Authentication auth) {
        return service.listar(categoria, saldoMinimo, UsuarioActual.desde(auth)).stream()
                .map(CuentaResponse::desde)
                .toList();
    }

    // POST /api/v1/cuentas/001/movimientos
    @Operation(summary = "Registrar un depósito o retiro",
               description = "Un CLIENTE solo puede operar sus propias cuentas; un ADMIN, cualquiera.")
    @ApiResponse(responseCode = "201", description = "Movimiento registrado", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Campos inválidos o cuerpo ilegible",
            content = @Content(mediaType = "application/problem+json",
                               schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "La cuenta no existe o no pertenece al usuario",
            content = @Content(mediaType = "application/problem+json",
                               schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Saldo insuficiente para el retiro",
            content = @Content(mediaType = "application/problem+json",
                               schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/{numero}/movimientos")
    @ResponseStatus(HttpStatus.CREATED)
    public MovimientoResponse registrarMovimiento(@Parameter(description = "Número de cuenta", example = "001") @PathVariable String numero,
                                                  @Valid @RequestBody MovimientoRequest request,
                                                  Authentication auth) {
        return MovimientoResponse.desde(
                service.registrarMovimiento(numero, request.tipo(), request.monto(), UsuarioActual.desde(auth)));
    }

    // POST /api/v1/cuentas/002/abonos  (cuenta de destino: puede ser de otra persona)
    @Operation(summary = "Abonar en una cuenta",
               description = "Acredita en cualquier cuenta existente, aunque sea de otra persona.")
    @ApiResponse(responseCode = "201", description = "Abono registrado", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Campos inválidos o cuerpo ilegible",
            content = @Content(mediaType = "application/problem+json",
                               schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "La cuenta de destino no existe",
            content = @Content(mediaType = "application/problem+json",
                               schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/{numero}/abonos")
    @ResponseStatus(HttpStatus.CREATED)
    public MovimientoResponse abonar(@Parameter(description = "Número de cuenta", example = "001") @PathVariable String numero,
                                     @Valid @RequestBody AbonoRequest request,
                                     Authentication auth) {
        return MovimientoResponse.desde(
                service.abonar(numero, request.monto(), UsuarioActual.desde(auth)));
    }

    // GET /api/v1/cuentas/001/movimientos?tipo=RETIRO
    @Operation(summary = "Listar movimientos",
               description = "Un CLIENTE solo puede ver los de sus cuentas. El filtro por tipo es opcional.")
    @ApiResponse(responseCode = "200", description = "Movimientos de la cuenta", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Tipo de movimiento no válido",
            content = @Content(mediaType = "application/problem+json",
                               schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "La cuenta no existe o no pertenece al usuario",
            content = @Content(mediaType = "application/problem+json",
                               schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/{numero}/movimientos")
    public List<MovimientoResponse> movimientos(
            @Parameter(description = "Número de cuenta", example = "001") @PathVariable String numero,
            @Parameter(description = "Filtra por tipo de movimiento") @RequestParam(required = false) TipoMovimiento tipo,
            Authentication auth) {
        return service.movimientos(numero, tipo, UsuarioActual.desde(auth)).stream()
                .map(MovimientoResponse::desde)
                .toList();
    }

    // GET /api/v1/cuentas/001/interes
    @Operation(summary = "Calcular el interés",
               description = "Solo para el rol ADMIN.")
    @ApiResponse(responseCode = "200", description = "Saldo, tasa e interés calculado", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "403", description = "El usuario no tiene el rol ADMIN",
            content = @Content(mediaType = "application/problem+json",
                               schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "La cuenta no existe",
            content = @Content(mediaType = "application/problem+json",
                               schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/{numero}/interes")
    @PreAuthorize("hasRole('ADMIN')")
    public InteresResponse interes(@Parameter(description = "Número de cuenta", example = "001") @PathVariable String numero, Authentication auth) {
        return InteresResponse.desde(service.calcularInteres(numero, UsuarioActual.desde(auth)));
    }
}
