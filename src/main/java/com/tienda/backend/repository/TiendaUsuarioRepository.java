package com.tienda.backend.repository;

import com.tienda.backend.model.TiendaUsuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TiendaUsuarioRepository extends JpaRepository<TiendaUsuario, Long> {
    
    List<TiendaUsuario> findByUsuarioId(Long usuarioId);

    List<TiendaUsuario> findByUsuarioEmail(String email);

    Optional<TiendaUsuario> findByTiendaIdAndUsuarioId(Long tiendaId, Long usuarioId);

    Optional<TiendaUsuario> findByTiendaIdAndUsuarioEmail(Long tiendaId, String email);

    List<TiendaUsuario> findByTiendaId(Long tiendaId);

    boolean existsByTiendaIdAndUsuarioId(Long tiendaId, Long usuarioId);

    boolean existsByTiendaIdAndUsuarioEmail(Long tiendaId, String email);
}
