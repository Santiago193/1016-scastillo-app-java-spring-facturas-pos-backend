package com.tienda.backend.repository;

import com.tienda.backend.model.Invitacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InvitacionRepository extends JpaRepository<Invitacion, Long> {
    
    Optional<Invitacion> findByToken(String token);

    List<Invitacion> findByEmailAndUsadaFalse(String email);

    List<Invitacion> findByTiendaId(Long tiendaId);
}
