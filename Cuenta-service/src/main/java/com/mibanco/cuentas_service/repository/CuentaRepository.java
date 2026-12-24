package com.mibanco.cuentas_service.repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mibanco.cuentas_service.domain.Cuenta;

public interface CuentaRepository extends JpaRepository<Cuenta, Long> {

    Optional<Cuenta> findByNumero(String numero);

    // PropietarioUsername navega la relación: propietario.username
    Optional<Cuenta> findByNumeroAndPropietarioUsername(String numero, String username);

    List<Cuenta> findByPropietarioUsername(String username);

    List<Cuenta> findByPropietarioUsernameAndSaldoGreaterThanEqual(String username, BigDecimal minimo);

    boolean existsByNumero(String numero);

    List<Cuenta> findBySaldoGreaterThanEqual(BigDecimal minimo);
}
