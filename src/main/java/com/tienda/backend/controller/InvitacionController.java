package com.tienda.backend.controller;

import com.tienda.backend.model.Invitacion;
import com.tienda.backend.model.Tienda;
import com.tienda.backend.model.TiendaUsuario;
import com.tienda.backend.model.User;
import com.tienda.backend.repository.InvitacionRepository;
import com.tienda.backend.repository.TiendaRepository;
import com.tienda.backend.repository.TiendaUsuarioRepository;
import com.tienda.backend.repository.UserRepository;
import com.tienda.backend.security.TiendaContextHolder;
import com.tienda.backend.service.EmailService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class InvitacionController {

    private static final Logger log = LoggerFactory.getLogger(InvitacionController.class);

    private final InvitacionRepository invitacionRepository;
    private final TiendaRepository tiendaRepository;
    private final TiendaUsuarioRepository tiendaUsuarioRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;

    /**
     * POST /api/tiendas/mia/invitaciones — Invita a un empleado (ADMIN).
     * Registra la invitación y le envía un correo electrónico formateado en HTML con su token único.
     */
    @PostMapping("/tiendas/mia/invitaciones")
    public ResponseEntity<?> invitarEmpleado(@RequestBody Map<String, Object> request) {
        Long tiendaId = TiendaContextHolder.getTiendaId();
        List<String> rolesContext = TiendaContextHolder.getRoles();

        if (tiendaId == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "No hay una tienda seleccionada en tu sesión"));
        }

        if (rolesContext == null || !rolesContext.contains("ADMIN")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Solo los Administradores pueden invitar empleados"));
        }

        String email = (String) request.get("email");
        @SuppressWarnings("unchecked")
        List<String> roles = (List<String>) request.get("roles");

        if (email == null || email.isBlank() || roles == null || roles.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Los campos 'email' y 'roles' son obligatorios"));
        }

        Tienda tienda = tiendaRepository.findById(tiendaId)
                .orElseThrow(() -> new RuntimeException("Tienda no encontrada"));

        // Validar si ya es miembro activo de esta tienda
        if (tiendaUsuarioRepository.existsByTiendaIdAndUsuarioEmail(tiendaId, email)) {
            return ResponseEntity.badRequest().body(Map.of("error", "El usuario ya pertenece a esta tienda"));
        }

        // Crear Invitación
        Invitacion invitacion = new Invitacion();
        invitacion.setEmail(email);
        invitacion.setTienda(tienda);
        invitacion.setToken(UUID.randomUUID().toString());
        invitacion.setRoles(roles);
        invitacion.setExpiraEn(LocalDateTime.now().plusHours(48)); // Expira en 48 horas
        invitacion.setUsada(false);

        invitacionRepository.save(invitacion);

        // Enlace para que el frontend de Angular maneje el formulario de contraseña
        String acceptLink = "http://localhost:4200/aceptar-invitacion?token=" + invitacion.getToken();
        
        // Crear plantilla HTML del correo para enviar al empleado
        String htmlContent = "<div style='font-family: Arial, sans-serif; max-width: 600px; margin: 0 auto; padding: 20px; border: 1px solid #e0e0e0; border-radius: 8px; box-shadow: 0 4px 6px rgba(0,0,0,0.05);'>"
                + "<div style='text-align: center; border-bottom: 2px solid #3498db; padding-bottom: 15px; margin-bottom: 20px;'>"
                + "<h1 style='color: #2c3e50; margin: 0;'>¡Hola!</h1>"
                + "</div>"
                + "<p style='font-size: 16px; color: #34495e;'>El administrador de la tienda <b>" + tienda.getNombre() + "</b> te ha invitado a unirte a su equipo de trabajo.</p>"
                + "<p style='font-size: 15px; color: #34495e;'>Se te han asignado las siguientes pantallas y permisos en la plataforma:</p>"
                + "<div style='background-color: #f8f9fa; padding: 15px; border-radius: 6px; margin: 15px 0; border-left: 4px solid #3498db;'>"
                + "<ul style='margin: 0; padding-left: 20px; font-size: 15px; color: #2c3e50;'>"
                + roles.stream().map(role -> "<li style='padding: 3px 0;'><b>" + role + "</b></li>").collect(Collectors.joining())
                + "</ul>"
                + "</div>"
                + "<p style='font-size: 15px; color: #34495e;'>Para aceptar esta invitación, configurar tu contraseña de acceso y empezar a trabajar, haz clic en el siguiente enlace:</p>"
                + "<div style='text-align: center; margin: 25px 0;'>"
                + "<a href='" + acceptLink + "' style='background-color: #3498db; color: white; padding: 12px 25px; text-decoration: none; border-radius: 4px; font-weight: bold; display: inline-block; box-shadow: 0 2px 4px rgba(52,152,219,0.3);'>Aceptar Invitación y Crear Cuenta</a>"
                + "</div>"
                + "<p style='color: #95a5a6; font-size: 12px; text-align: center; border-top: 1px solid #f0f0f0; padding-top: 15px; margin-top: 20px;'>"
                + "Esta invitación expira en 48 horas de forma automática. Si no esperabas esta invitación, puedes ignorarla de manera segura."
                + "</p>"
                + "</div>";

        // Enviar el correo usando el servicio de correo
        boolean correoEnviado = emailService.enviarCorreoDesdeTienda(
                email, 
                "Invitación para unirte al equipo de " + tienda.getNombre(), 
                htmlContent
        );

        return ResponseEntity.ok(Map.of(
                "mensaje", "Invitación creada con éxito",
                "email", email,
                "token", invitacion.getToken(),
                "roles", roles,
                "correoEnviado", correoEnviado,
                "enlaceRegistro", acceptLink
        ));
    }

    /**
     * GET /api/invitaciones/publica/{token} — Obtiene los detalles públicos de una invitación para que el frontend los muestre.
     */
    @GetMapping("/invitaciones/publica/{token}")
    public ResponseEntity<?> verInvitacionPublica(@PathVariable String token) {
        Optional<Invitacion> invitacionOpt = invitacionRepository.findByToken(token);

        if (invitacionOpt.isEmpty() || invitacionOpt.get().getUsada() || invitacionOpt.get().getExpiraEn().isBefore(LocalDateTime.now())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "Invitación inválida, vencida o ya utilizada"));
        }

        Invitacion invitacion = invitacionOpt.get();

        // Verificar si el usuario ya existe en el sistema para indicarle al frontend
        boolean usuarioExiste = userRepository.findByEmail(invitacion.getEmail()).isPresent();

        return ResponseEntity.ok(Map.of(
                "email", invitacion.getEmail(),
                "tiendaNombre", invitacion.getTienda().getNombre(),
                "roles", invitacion.getRoles(),
                "usuarioExiste", usuarioExiste
        ));
    }

    /**
     * GET /api/tiendas/mia/usuarios — Lista los miembros de la tienda del admin (ADMIN).
     */
    @GetMapping("/tiendas/mia/usuarios")
    public ResponseEntity<?> listarMiembrosTienda() {
        Long tiendaId = TiendaContextHolder.getTiendaId();
        List<String> rolesContext = TiendaContextHolder.getRoles();

        if (tiendaId == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "No hay una tienda seleccionada en tu sesión"));
        }

        if (rolesContext == null || !rolesContext.contains("ADMIN")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Solo los Administradores pueden ver la lista de miembros"));
        }

        List<TiendaUsuario> membresias = tiendaUsuarioRepository.findByTiendaId(tiendaId);

        List<Map<String, Object>> miembros = membresias.stream().map(m -> Map.of(
                "userId", m.getUsuario().getId(),
                "email", m.getUsuario().getEmail(),
                "nombre", m.getUsuario().getNombre() != null ? m.getUsuario().getNombre() : m.getUsuario().getEmail().split("@")[0],
                "roles", m.getRoles(),
                "estado", m.getEstado(),
                "activo", m.getUsuario().getActivo()
        )).collect(Collectors.toList());

        return ResponseEntity.ok(miembros);
    }

    /**
     * PUT /api/tiendas/mia/usuarios/{userId}/roles — Edita los roles de un usuario en la tienda (ADMIN).
     */
    @PutMapping("/tiendas/mia/usuarios/{userId}/roles")
    public ResponseEntity<?> editarRolesUsuario(@PathVariable Long userId, @RequestBody Map<String, Object> request) {
        Long tiendaId = TiendaContextHolder.getTiendaId();
        List<String> rolesContext = TiendaContextHolder.getRoles();

        if (tiendaId == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "No hay una tienda seleccionada en tu sesión"));
        }

        if (rolesContext == null || !rolesContext.contains("ADMIN")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Solo los Administradores pueden cambiar roles"));
        }

        @SuppressWarnings("unchecked")
        List<String> nuevosRoles = (List<String>) request.get("roles");
        if (nuevosRoles == null || nuevosRoles.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "El campo 'roles' no puede estar vacío"));
        }

        Optional<TiendaUsuario> membresiaOpt = tiendaUsuarioRepository.findByTiendaIdAndUsuarioId(tiendaId, userId);
        if (membresiaOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "El usuario no pertenece a esta tienda"));
        }

        TiendaUsuario membresia = membresiaOpt.get();
        membresia.setRoles(nuevosRoles);
        tiendaUsuarioRepository.save(membresia);

        log.info("Roles actualizados para usuario id {} por admin en tienda {}", userId, tiendaId);

        return ResponseEntity.ok(Map.of(
                "mensaje", "Roles actualizados con éxito",
                "userId", userId,
                "roles", nuevosRoles
        ));
    }

    /**
     * DELETE /api/tiendas/mia/usuarios/{userId} — Elimina a un usuario de la tienda (ADMIN).
     */
    @DeleteMapping("/tiendas/mia/usuarios/{userId}")
    public ResponseEntity<?> eliminarUsuarioDeTienda(@PathVariable Long userId) {
        Long tiendaId = TiendaContextHolder.getTiendaId();
        List<String> rolesContext = TiendaContextHolder.getRoles();
        User adminActual = TiendaContextHolder.getUsuario();

        if (tiendaId == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "No hay una tienda seleccionada en tu sesión"));
        }

        if (rolesContext == null || !rolesContext.contains("ADMIN")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Solo los Administradores pueden eliminar miembros"));
        }

        if (adminActual != null && adminActual.getId().equals(userId)) {
            return ResponseEntity.badRequest().body(Map.of("error", "No puedes eliminarte a ti mismo de tu propia tienda"));
        }

        Optional<TiendaUsuario> membresiaOpt = tiendaUsuarioRepository.findByTiendaIdAndUsuarioId(tiendaId, userId);
        if (membresiaOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "El usuario no pertenece a esta tienda"));
        }

        tiendaUsuarioRepository.delete(membresiaOpt.get());

        log.info("Usuario id {} eliminado de la tienda {} por admin id {}", userId, tiendaId, adminActual != null ? adminActual.getId() : "desconocido");

        return ResponseEntity.ok(Map.of("mensaje", "Usuario eliminado de la tienda con éxito"));
    }
}
