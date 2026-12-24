package com.mibanco.cuentas_service.controller;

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

@RestController
@RequestMapping("/api/v1/cuentas")
public class CuentaController {

    private final CuentaService service;

    public CuentaController(CuentaService service) {
        this.service = service;
    }

    // POST /api/v1/cuentas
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
    @GetMapping("/{numero}")
    public CuentaResponse buscar(@PathVariable String numero, Authentication auth) {
        return CuentaResponse.desde(service.buscar(numero, UsuarioActual.desde(auth)));
    }

    // GET /api/v1/cuentas?categoria=PREMIUM
    // GET /api/v1/cuentas?saldoMinimo=5000
    @GetMapping
    public List<CuentaResponse> listar(
            @RequestParam(required = false) Categoria categoria,
            @RequestParam(required = false) BigDecimal saldoMinimo,
            Authentication auth) {
        return service.listar(categoria, saldoMinimo, UsuarioActual.desde(auth)).stream()
                .map(CuentaResponse::desde)
                .toList();
    }

    // POST /api/v1/cuentas/001/movimientos
    @PostMapping("/{numero}/movimientos")
    @ResponseStatus(HttpStatus.CREATED)
    public MovimientoResponse registrarMovimiento(@PathVariable String numero,
                                                  @Valid @RequestBody MovimientoRequest request,
                                                  Authentication auth) {
        return MovimientoResponse.desde(
                service.registrarMovimiento(numero, request.tipo(), request.monto(), UsuarioActual.desde(auth)));
    }

    // POST /api/v1/cuentas/002/abonos  (cuenta de destino: puede ser de otra persona)
    @PostMapping("/{numero}/abonos")
    @ResponseStatus(HttpStatus.CREATED)
    public MovimientoResponse abonar(@PathVariable String numero,
                                     @Valid @RequestBody AbonoRequest request,
                                     Authentication auth) {
        return MovimientoResponse.desde(
                service.abonar(numero, request.monto(), UsuarioActual.desde(auth)));
    }

    // GET /api/v1/cuentas/001/movimientos?tipo=RETIRO
    @GetMapping("/{numero}/movimientos")
    public List<MovimientoResponse> movimientos(
            @PathVariable String numero,
            @RequestParam(required = false) TipoMovimiento tipo,
            Authentication auth) {
        return service.movimientos(numero, tipo, UsuarioActual.desde(auth)).stream()
                .map(MovimientoResponse::desde)
                .toList();
    }

    // GET /api/v1/cuentas/001/interes
    @GetMapping("/{numero}/interes")
    @PreAuthorize("hasRole('ADMIN')")
    public InteresResponse interes(@PathVariable String numero, Authentication auth) {
        return InteresResponse.desde(service.calcularInteres(numero, UsuarioActual.desde(auth)));
    }
}
