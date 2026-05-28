package com.tienda.backend.security;

import com.tienda.backend.model.User;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

public class TiendaContextHolder {

    public static Long getTiendaId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof TiendaUserPrincipal principal) {
            return principal.getTiendaId();
        }
        return null;
    }

    public static User getUsuario() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof TiendaUserPrincipal principal) {
            return principal.getUser();
        }
        return null;
    }

    public static List<String> getRoles() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof TiendaUserPrincipal principal) {
            return principal.getRoles();
        }
        return List.of();
    }
}
