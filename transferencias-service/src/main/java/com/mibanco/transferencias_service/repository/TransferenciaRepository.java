package com.mibanco.transferencias_service.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mibanco.transferencias_service.domain.Transferencia;

public interface TransferenciaRepository extends JpaRepository<Transferencia, Long> {

    // Filtrar por usuario en la consulta: una transferencia ajena es como si no existiera
    Optional<Transferencia> findByIdAndUsuario(Long id, String usuario);

    List<Transferencia> findByUsuarioOrderByFechaDesc(String usuario);
}
