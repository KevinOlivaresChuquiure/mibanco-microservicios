package com.mibanco.transferencias_service.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mibanco.transferencias_service.domain.OutboxEvento;

public interface OutboxRepository extends JpaRepository<OutboxEvento, Long> {
    List<OutboxEvento> findTop50ByPublicadoEnIsNullOrderByIdAsc();
}
