package com.mibanco.cuentas_service.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.mibanco.cuentas_service.domain.Rol;
import com.mibanco.cuentas_service.domain.Usuario;
import com.mibanco.cuentas_service.repository.UsuarioRepository;

/** Crea los usuarios de prueba al arrancar, si todavía no existen. Solo para desarrollo. */
@Configuration
@Profile("!prod")
@Component
public class DatosIniciales implements CommandLineRunner {

    private final UsuarioRepository repository;
    private final PasswordEncoder encoder;

    public DatosIniciales(UsuarioRepository repository, PasswordEncoder encoder) {
        this.repository = repository;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        crearSiNoExiste("cliente", "cliente123", Rol.CLIENTE);
        crearSiNoExiste("luis", "luis123", Rol.CLIENTE);
        crearSiNoExiste("admin", "admin123", Rol.ADMIN);
    }

    private void crearSiNoExiste(String username, String password, Rol rol) {
        if (!repository.existsByUsername(username)) {
            repository.save(new Usuario(username, encoder.encode(password), rol));
        }
    }
}
