package com.tienda.backend;

import com.tienda.backend.model.User;
import com.tienda.backend.repository.UserRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataInitializer {
@Autowired
private PasswordEncoder passwordEncoder;
    @Bean
    CommandLineRunner initDatabase(UserRepository repository) {
        return args -> {
            if (repository.findByUsername("admin").isEmpty()) {
                User admin = new User();
                admin.setUsername("admin");
                // Nota: En un proyecto real usaríamos BCryptPasswordEncoder
                admin.setPassword(passwordEncoder.encode("1234"));
                admin.setRole("ADMIN");
                
                repository.save(admin);
                System.out.println("✅ Usuario ADMIN creado con éxito");
            }
        };
    }
}