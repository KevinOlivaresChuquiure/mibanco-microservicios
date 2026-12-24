package com.mibanco.transferencias_service.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mibanco.transferencias_service.domain.Transferencia;
import com.mibanco.transferencias_service.dto.TransferenciaRequest;
import com.mibanco.transferencias_service.dto.TransferenciaResponse;
import com.mibanco.transferencias_service.service.TransferenciaService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/transferencias")
public class TransferenciaController {

    private final TransferenciaService service;

    public TransferenciaController(TransferenciaService service) {
        this.service = service;
    }

    // El usuario sale del token, nunca del cuerpo de la petición
    // 202: la transferencia se aceptó, pero se procesa después
    @PostMapping
    public ResponseEntity<TransferenciaResponse> transferir(@Valid @RequestBody TransferenciaRequest request,
                                                            Authentication auth) {
        Transferencia t = service.solicitar(
                request.origen(), request.destino(), request.monto(), auth.getName());
        URI location = URI.create("/api/v1/transferencias/" + t.getId());
        return ResponseEntity.accepted().location(location).body(TransferenciaResponse.desde(t));
    }

    @GetMapping("/{id}")
    public TransferenciaResponse buscar(@PathVariable Long id, Authentication auth) {
        return TransferenciaResponse.desde(service.buscar(id, auth.getName()));
    }

    @GetMapping
    public List<TransferenciaResponse> listar(Authentication auth) {
        return service.listar(auth.getName()).stream()
                .map(TransferenciaResponse::desde)
                .toList();
    }
}
