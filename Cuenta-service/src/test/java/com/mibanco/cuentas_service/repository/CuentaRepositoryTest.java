package com.mibanco.cuentas_service.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import com.mibanco.cuentas_service.TestcontainersConfiguration;
import com.mibanco.cuentas_service.domain.Cuenta;
import com.mibanco.cuentas_service.domain.Rol;
import com.mibanco.cuentas_service.domain.Usuario;
import org.junit.jupiter.api.BeforeEach;

// Solo carga la capa JPA, contra MySQL en Docker; cada test hace rollback al terminar
@DataJpaTest
@Import(TestcontainersConfiguration.class)
class CuentaRepositoryTest {

    @Autowired
    private CuentaRepository repository;

    @Autowired
    private TestEntityManager entityManager;

    private Usuario propietario;

    @BeforeEach
    void crearPropietario() {
        propietario = entityManager.persistAndFlush(new Usuario("ana", "hash", Rol.CLIENTE));
    }

    @Test
    void findByNumeroAndPropietarioUsernameNoDevuelveCuentasAjenas() {
        entityManager.persistAndFlush(new Cuenta("Ana", "001", new BigDecimal("1500.00"), propietario));
        entityManager.clear();

        assertThat(repository.findByNumeroAndPropietarioUsername("001", "ana")).isPresent();
        assertThat(repository.findByNumeroAndPropietarioUsername("001", "luis")).isEmpty();
    }

    @Test
    void findByNumeroDevuelveLaCuentaCuandoExiste() {
        entityManager.persistAndFlush(new Cuenta("Ana", "001", new BigDecimal("1500.00"), propietario));
        // Vacía el contexto de persistencia para que la consulta lea de la base de datos
        entityManager.clear();

        assertThat(repository.findByNumero("001")).hasValueSatisfying(cuenta -> {
            assertThat(cuenta.getTitular()).isEqualTo("Ana");
            assertThat(cuenta.getNumero()).isEqualTo("001");
            assertThat(cuenta.getSaldo()).isEqualByComparingTo("1500.00");
        });
    }

    @Test
    void findByNumeroDevuelveVacioCuandoNoExiste() {
        entityManager.persistAndFlush(new Cuenta("Ana", "001", new BigDecimal("1500.00"), propietario));

        assertThat(repository.findByNumero("999")).isEmpty();
    }

    @Test
    void guardarUnNumeroDuplicadoLanzaDataIntegrityViolationException() {
        repository.saveAndFlush(new Cuenta("Ana", "001", new BigDecimal("1500.00"), propietario));
        Cuenta duplicada = new Cuenta("Luis", "001", new BigDecimal("200.00"), propietario);

        assertThatThrownBy(() -> repository.saveAndFlush(duplicada))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void findBySaldoGreaterThanEqualDevuelveSoloLasCuentasCorrectas() {
        entityManager.persist(new Cuenta("Ana", "001", new BigDecimal("999.99"), propietario));
        entityManager.persist(new Cuenta("Luis", "002", new BigDecimal("1000.00"), propietario));
        entityManager.persist(new Cuenta("Marta", "003", new BigDecimal("5000.00"), propietario));
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.findBySaldoGreaterThanEqual(new BigDecimal("1000.00")))
                .extracting(Cuenta::getNumero)
                .containsExactlyInAnyOrder("002", "003");
    }
}
