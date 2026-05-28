package com.tienda.backend.security;

import com.tienda.backend.model.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

public class TiendaUserPrincipal implements UserDetails {

    private final User user;
    private final Long tiendaId;
    private final List<String> roles;

    public TiendaUserPrincipal(User user, Long tiendaId, List<String> roles) {
        this.user = user;
        this.tiendaId = tiendaId;
        this.roles = roles;
    }

    public User getUser() {
        return user;
    }

    public Long getTiendaId() {
        return tiendaId;
    }

    public List<String> getRoles() {
        return roles;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        if (roles == null) {
            return List.of();
        }
        return roles.stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .collect(Collectors.toList());
    }

    @Override
    public String getPassword() {
        return user.getPassword();
    }

    @Override
    public String getUsername() {
        return user.getEmail();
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
        return user.getActivo();
    }
}
