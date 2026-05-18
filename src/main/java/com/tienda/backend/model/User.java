package com.tienda.backend.model;

import jakarta.persistence.*;
import lombok.Data;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

@Entity
@Table(name = "usuarios")
@Data
public class User implements UserDetails { // <--- VITAL: Implementar esta interfaz
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String username;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    private String role; // "ADMIN" o "EMPLEADO"

    // --- MÉTODOS DE USERDETAILS (Lo que Spring Security necesita) ---

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        // Convierte tu string de rol en un objeto que Spring entiende
        // Se suele usar el prefijo ROLE_ por convención
        return List.of(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Override
    public boolean isAccountNonExpired() {
        return true; // Cambiar si manejas expiración de cuentas
    }

    @Override
    public boolean isAccountNonLocked() {
        return true; // Cambiar si manejas bloqueo de usuarios
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }
}