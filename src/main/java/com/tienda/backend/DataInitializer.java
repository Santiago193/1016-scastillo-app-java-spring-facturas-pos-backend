package com.tienda.backend;

import com.tienda.backend.model.Tienda;
import com.tienda.backend.model.TiendaUsuario;
import com.tienda.backend.model.User;
import com.tienda.backend.repository.TiendaRepository;
import com.tienda.backend.repository.TiendaUsuarioRepository;
import com.tienda.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

@Configuration
@RequiredArgsConstructor
public class DataInitializer {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final PasswordEncoder passwordEncoder;
    private final TiendaRepository tiendaRepository;
    private final TiendaUsuarioRepository tiendaUsuarioRepository;

    @Bean
    CommandLineRunner initDatabase(UserRepository repository) {
        return args -> {
            String defaultEmail = "admin@tienda.com";
            
            if (repository.findByEmail(defaultEmail).isEmpty()) {
                // 1. Crear Tienda por defecto
                Tienda tienda = new Tienda();
                tienda.setNombre("Tienda Principal");
                tienda.setRuc("1234567890001");
                tienda.setEmail(defaultEmail);
                tienda.setTelefono("555-0199");
                tienda.setActivo(true);
                tienda = tiendaRepository.save(tienda);
                log.info("✅ Tienda por defecto 'Tienda Principal' creada");

                // 2. Crear Usuario Admin por defecto
                User admin = new User();
                admin.setEmail(defaultEmail);
                admin.setNombre("Administrador");
                admin.setPassword(passwordEncoder.encode("1234"));
                admin.setActivo(true);
                admin = repository.save(admin);
                log.info("✅ Usuario ADMIN por defecto '{}' creado con contraseña '1234'", defaultEmail);

                // 3. Asociar Usuario con Tienda como ADMIN
                TiendaUsuario membresia = new TiendaUsuario();
                membresia.setTienda(tienda);
                membresia.setUsuario(admin);
                membresia.setRoles(List.of("ADMIN"));
                membresia.setEstado("ACTIVO");
                tiendaUsuarioRepository.save(membresia);
                log.info("✅ Membresía ADMIN establecida para '{}' en 'Tienda Principal'", defaultEmail);
            }
        };
    }
}