package com.mibanco.cuentas_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mibanco.cuentas_service.domain.TransferenciaProcesada;

public interface TransferenciaProcesadaRepository extends JpaRepository<TransferenciaProcesada, Long> {
}
