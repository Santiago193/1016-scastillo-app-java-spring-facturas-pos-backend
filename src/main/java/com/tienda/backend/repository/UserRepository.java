package com.tienda.backend.repository;

import com.tienda.backend.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    // Esto nos permitirá buscar al usuario en el login
    Optional<User> findByUsername(String username);
}