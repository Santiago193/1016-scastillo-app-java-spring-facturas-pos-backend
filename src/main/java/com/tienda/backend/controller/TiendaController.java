package com.tienda.backend.controller;

import com.tienda.backend.model.Tienda;
import com.tienda.backend.repository.TiendaRepository;
import com.tienda.backend.security.TiendaContextHolder;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/tiendas")
@RequiredArgsConstructor
public class TiendaController {

    private final TiendaRepository tiendaRepository;

    /**
     * GET /api/tiendas/mia — Obtiene los datos de la tienda activa en el contexto del usuario.
     */
    @GetMapping("/mia")
    public ResponseEntity<?> obtenerTiendaActual() {
        Long tiendaId = TiendaContextHolder.getTiendaId();
        if (tiendaId == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "No hay una tienda seleccionada en tu sesión"));
        }

        Optional<Tienda> tiendaOpt = tiendaRepository.findById(tiendaId);
        if (tiendaOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Tienda no encontrada"));
        }

        return ResponseEntity.ok(tiendaOpt.get());
    }

    /**
     * PUT /api/tiendas/mia — Edita los datos de la tienda activa (Requiere rol ADMIN).
     */
    @PutMapping("/mia")
    public ResponseEntity<?> editarTiendaActual(@RequestBody Tienda detalles) {
        Long tiendaId = TiendaContextHolder.getTiendaId();
        List<String> roles = TiendaContextHolder.getRoles();

        if (tiendaId == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "No hay una tienda seleccionada en tu sesión"));
        }

        if (roles == null || !roles.contains("ADMIN")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "No tienes permisos de Administrador para editar los datos de esta tienda"));
        }

        Optional<Tienda> tiendaOpt = tiendaRepository.findById(tiendaId);
        if (tiendaOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Tienda no encontrada"));
        }

        Tienda tienda = tiendaOpt.get();
        tienda.setNombre(detalles.getNombre());
        tienda.setRuc(detalles.getRuc());
        tienda.setEmail(detalles.getEmail());
        tienda.setTelefono(detalles.getTelefono());
        if (detalles.getActivo() != null) {
            tienda.setActivo(detalles.getActivo());
        }
        Tienda guardada = tiendaRepository.save(tienda);
        return ResponseEntity.ok(guardada);
    }
}
