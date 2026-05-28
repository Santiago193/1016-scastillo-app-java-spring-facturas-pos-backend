package com.tienda.backend.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

@Entity
@Table(name = "usuarios")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class User implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String email;

    @Column(nullable = true) // Nullable para soportar usuarios de Google que no configuran contraseña local
    private String password;

    private String nombre;

    @Column(name = "google_id", unique = true)
    private String googleId;

    @Column(nullable = false)
    private Boolean activo = true;

    // --- MÉTODOS DE USERDETAILS ---

    @Override
    public String getUsername() {
        return this.email; // El identificador principal pasa a ser el email
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        // En multi-tenant, los roles se extraen del JWT y se inyectan en el filtro de seguridad
        return List.of();
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return this.activo;
    }
}