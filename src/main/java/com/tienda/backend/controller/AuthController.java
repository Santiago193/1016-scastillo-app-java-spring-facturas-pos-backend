package com.tienda.backend.controller;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.tienda.backend.model.Invitacion;
import com.tienda.backend.model.Tienda;
import com.tienda.backend.model.TiendaUsuario;
import com.tienda.backend.model.User;
import com.tienda.backend.repository.InvitacionRepository;
import com.tienda.backend.repository.TiendaRepository;
import com.tienda.backend.repository.TiendaUsuarioRepository;
import com.tienda.backend.repository.UserRepository;
import com.tienda.backend.security.JwtService;
import com.tienda.backend.security.TiendaContextHolder;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final UserRepository userRepository;
    private final TiendaRepository tiendaRepository;
    private final TiendaUsuarioRepository tiendaUsuarioRepository;
    private final InvitacionRepository invitacionRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;

    @Value("${google.client-id:}")
    private String googleClientId;

    /**
     * REGISTRO: Crea una nueva tienda y asigna al usuario como ADMIN de la misma.
     */
    @PostMapping("/register")
    public ResponseEntity<?> registrarTienda(@RequestBody Map<String, String> request) {
        String nombreTienda = request.get("nombreTienda");
        String ruc = request.get("ruc");
        String email = request.get("email");
        String password = request.get("password");
        String nombre = request.get("nombre");

        if (nombreTienda == null || nombreTienda.isBlank() || email == null || email.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Los campos 'nombreTienda' y 'email' son obligatorios"));
        }

        // 1. Obtener o crear el usuario
        Optional<User> usuarioExistente = userRepository.findByEmail(email);
        User user;
        if (usuarioExistente.isPresent()) {
            user = usuarioExistente.get();
            // Si ya existe pero no tiene contraseña y se envía una, se la asignamos
            if ((user.getPassword() == null || user.getPassword().isBlank()) && password != null && !password.isBlank()) {
                user.setPassword(passwordEncoder.encode(password));
                userRepository.save(user);
            }
        } else {
            if (password == null || password.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Se requiere una contraseña para registrarse"));
            }
            user = new User();
            user.setEmail(email);
            user.setNombre(nombre != null ? nombre : email.split("@")[0]);
            user.setPassword(passwordEncoder.encode(password));
            user.setActivo(true);
            user = userRepository.save(user);
        }

        // 2. Crear la Tienda
        Tienda tienda = new Tienda();
        tienda.setNombre(nombreTienda);
        tienda.setRuc(ruc);
        tienda.setEmail(email);
        tienda.setActivo(true);
        tienda = tiendaRepository.save(tienda);

        // 3. Crear relación TiendaUsuario (Membresía) como ADMIN
        TiendaUsuario membresia = new TiendaUsuario();
        membresia.setTienda(tienda);
        membresia.setUsuario(user);
        membresia.setRoles(List.of("ADMIN"));
        membresia.setEstado("ACTIVO");
        tiendaUsuarioRepository.save(membresia);

        // 4. Generar Token JWT para esta tienda
        String token = jwtService.generateToken(user, tienda.getId(), List.of("ADMIN"));

        log.info("Tienda registrada con éxito: {} por usuario {}", nombreTienda, email);

        return ResponseEntity.ok(Map.of(
                "token", token,
                "userId", user.getId(),
                "email", user.getEmail(),
                "nombre", user.getNombre(),
                "tiendaId", tienda.getId(),
                "tiendaNombre", tienda.getNombre(),
                "roles", List.of("ADMIN")
        ));
    }

    /**
     * LOGIN: Autenticación tradicional con Email y Contraseña.
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> credentials) {
        String email = credentials.get("email");
        String password = credentials.get("password");

        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Los campos 'email' y 'password' son obligatorios"));
        }

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, password)
            );

            User user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("Usuario no encontrado post-auth"));

            // Obtener membresías de tienda del usuario
            List<TiendaUsuario> membresias = tiendaUsuarioRepository.findByUsuarioId(user.getId())
                    .stream()
                    .filter(m -> m.getTienda().getActivo() && "ACTIVO".equals(m.getEstado()))
                    .collect(Collectors.toList());

            if (membresias.isEmpty()) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(Map.of("error", "El usuario no pertenece a ninguna tienda activa o su invitación está pendiente"));
            }

            // Por defecto, loguear en la primera tienda de la lista
            TiendaUsuario membresiaDefault = membresias.get(0);
            Tienda tienda = membresiaDefault.getTienda();
            List<String> roles = membresiaDefault.getRoles();

            String token = jwtService.generateToken(user, tienda.getId(), roles);

            // Estructurar lista de tiendas a las que tiene acceso el usuario
            List<Map<String, Object>> tiendasDisponibles = membresias.stream().map(m -> Map.of(
                    "tiendaId", m.getTienda().getId(),
                    "tiendaNombre", m.getTienda().getNombre(),
                    "roles", m.getRoles()
            )).collect(Collectors.toList());

            log.info("Login exitoso para usuario: {} en tienda: {}", email, tienda.getNombre());

            return ResponseEntity.ok(Map.of(
                    "token", token,
                    "userId", user.getId(),
                    "email", user.getEmail(),
                    "nombre", user.getNombre() != null ? user.getNombre() : user.getEmail().split("@")[0],
                    "tiendaId", tienda.getId(),
                    "tiendaNombre", tienda.getNombre(),
                    "roles", roles,
                    "tiendasDisponibles", tiendasDisponibles
            ));

        } catch (BadCredentialsException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Credenciales inválidas"));
        } catch (Exception e) {
            log.error("Error inesperado en login: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Error interno en el servidor"));
        }
    }

    /**
     * GOOGLE LOGIN: Valida token enviado por el frontend e inicia sesión.
     */
    @PostMapping("/google")
    public ResponseEntity<?> googleLogin(@RequestBody Map<String, String> request) {
        String googleToken = request.get("googleToken");
        if (googleToken == null || googleToken.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "El 'googleToken' es requerido"));
        }

        try {
            String email = null;
            String name = null;
            String googleId = null;

            // Soporte para pruebas locales / mock tokens
            if (googleToken.startsWith("mock_")) {
                email = googleToken.substring(5);
                name = email.split("@")[0];
                googleId = "g_" + email.hashCode();
                log.info("Google Auth Mock usado para email: {}", email);
            } else {
                // Validación oficial
                if (googleClientId == null || googleClientId.isBlank()) {
                    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                            .body(Map.of("error", "Google Client ID no está configurado en el backend. Use token 'mock_correo@ejemplo.com' para pruebas locales."));
                }
                GoogleIdTokenVerifier verifier = new GoogleIdTokenVerifier.Builder(new NetHttpTransport(), GsonFactory.getDefaultInstance())
                        .setAudience(Collections.singletonList(googleClientId))
                        .build();

                GoogleIdToken idToken = verifier.verify(googleToken);
                if (idToken == null) {
                    return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Token de Google inválido"));
                }

                GoogleIdToken.Payload payload = idToken.getPayload();
                email = payload.getEmail();
                name = (String) payload.get("name");
                googleId = payload.getSubject();
            }

            // Buscar usuario
            Optional<User> userOpt = userRepository.findByEmail(email);
            User user;

            if (userOpt.isPresent()) {
                user = userOpt.get();
                if (user.getGoogleId() == null) {
                    user.setGoogleId(googleId);
                    userRepository.save(user);
                }
            } else {
                // Si no existe, verificar si tiene alguna invitación pendiente
                List<Invitacion> invitaciones = invitacionRepository.findByEmailAndUsadaFalse(email);
                if (invitaciones.isEmpty()) {
                    // No está registrado y tampoco tiene invitaciones -> No puede entrar, debe registrarse/crear tienda primero
                    return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                            "error", "El correo de Google no está registrado ni tiene invitaciones pendientes. Registre su tienda primero.",
                            "requiresRegistration", true,
                            "email", email,
                            "nombre", name
                    ));
                }

                // Crear usuario base desde Google
                user = new User();
                user.setEmail(email);
                user.setNombre(name != null ? name : email.split("@")[0]);
                user.setGoogleId(googleId);
                user.setActivo(true);
                user = userRepository.save(user);

                // Aceptar todas sus invitaciones pendientes automáticamente
                for (Invitacion inv : invitaciones) {
                    inv.setUsada(true);
                    invitacionRepository.save(inv);

                    TiendaUsuario membresia = new TiendaUsuario();
                    membresia.setTienda(inv.getTienda());
                    membresia.setUsuario(user);
                    membresia.setRoles(inv.getRoles());
                    membresia.setEstado("ACTIVO");
                    tiendaUsuarioRepository.save(membresia);
                }
            }

            // Cargar membresías de tiendas
            List<TiendaUsuario> membresias = tiendaUsuarioRepository.findByUsuarioId(user.getId())
                    .stream()
                    .filter(m -> m.getTienda().getActivo() && "ACTIVO".equals(m.getEstado()))
                    .collect(Collectors.toList());

            if (membresias.isEmpty()) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(Map.of("error", "El usuario no pertenece a ninguna tienda activa"));
            }

            TiendaUsuario membresiaDefault = membresias.get(0);
            Tienda tienda = membresiaDefault.getTienda();
            List<String> roles = membresiaDefault.getRoles();

            String token = jwtService.generateToken(user, tienda.getId(), roles);

            List<Map<String, Object>> tiendasDisponibles = membresias.stream().map(m -> Map.of(
                    "tiendaId", m.getTienda().getId(),
                    "tiendaNombre", m.getTienda().getNombre(),
                    "roles", m.getRoles()
            )).collect(Collectors.toList());

            log.info("Login con Google exitoso: {} en tienda: {}", email, tienda.getNombre());

            return ResponseEntity.ok(Map.of(
                    "token", token,
                    "userId", user.getId(),
                    "email", user.getEmail(),
                    "nombre", user.getNombre(),
                    "tiendaId", tienda.getId(),
                    "tiendaNombre", tienda.getNombre(),
                    "roles", roles,
                    "tiendasDisponibles", tiendasDisponibles
            ));

        } catch (Exception e) {
            log.error("Error en Google Login: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Error durante la autenticación con Google: " + e.getMessage()));
        }
    }

    /**
     * SWITCH STORE: Permite cambiar el contexto de tienda si pertenece a ella.
     */
    @PostMapping("/switch-store")
    public ResponseEntity<?> switchStore(@RequestBody Map<String, Long> request) {
        Long tiendaId = request.get("tiendaId");
        if (tiendaId == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "El 'tiendaId' es requerido"));
        }

        User user = TiendaContextHolder.getUsuario();
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "No autenticado"));
        }

        Optional<TiendaUsuario> membresiaOpt = tiendaUsuarioRepository.findByTiendaIdAndUsuarioId(tiendaId, user.getId());
        if (membresiaOpt.isEmpty() || !"ACTIVO".equals(membresiaOpt.get().getEstado())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "No tienes acceso a esta tienda"));
        }

        TiendaUsuario membresia = membresiaOpt.get();
        String token = jwtService.generateToken(user, membresia.getTienda().getId(), membresia.getRoles());

        log.info("Usuario {} cambió con éxito a la tienda: {}", user.getEmail(), membresia.getTienda().getNombre());

        return ResponseEntity.ok(Map.of(
                "token", token,
                "tiendaId", membresia.getTienda().getId(),
                "tiendaNombre", membresia.getTienda().getNombre(),
                "roles", membresia.getRoles()
        ));
    }

    /**
     * SETUP PASSWORD: Para que un usuario invitado configure su contraseña por primera vez.
     */
    @PostMapping("/setup-password")
    public ResponseEntity<?> setupPassword(@RequestBody Map<String, String> request) {
        String token = request.get("token");
        String password = request.get("password");
        String nombre = request.get("nombre");

        if (token == null || token.isBlank() || password == null || password.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Los campos 'token' y 'password' son requeridos"));
        }

        Optional<Invitacion> invitacionOpt = invitacionRepository.findByToken(token);
        if (invitacionOpt.isEmpty() || invitacionOpt.get().getUsada() || invitacionOpt.get().getExpiraEn().isBefore(LocalDateTime.now())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invitación inválida, expirada o ya utilizada"));
        }

        Invitacion invitacion = invitacionOpt.get();

        // Crear o actualizar usuario
        Optional<User> userOpt = userRepository.findByEmail(invitacion.getEmail());
        User user;

        if (userOpt.isPresent()) {
            user = userOpt.get();
            user.setPassword(passwordEncoder.encode(password));
            if (nombre != null && !nombre.isBlank()) {
                user.setNombre(nombre);
            }
            user = userRepository.save(user);
        } else {
            user = new User();
            user.setEmail(invitacion.getEmail());
            user.setNombre(nombre != null && !nombre.isBlank() ? nombre : invitacion.getEmail().split("@")[0]);
            user.setPassword(passwordEncoder.encode(password));
            user.setActivo(true);
            user = userRepository.save(user);
        }

        // Marcar invitación como usada
        invitacion.setUsada(true);
        invitacionRepository.save(invitacion);

        // Crear/Activar membresía en la tienda
        Optional<TiendaUsuario> membresiaOpt = tiendaUsuarioRepository.findByTiendaIdAndUsuarioId(invitacion.getTienda().getId(), user.getId());
        TiendaUsuario membresia;
        if (membresiaOpt.isPresent()) {
            membresia = membresiaOpt.get();
            membresia.setEstado("ACTIVO");
            membresia.setRoles(invitacion.getRoles());
        } else {
            membresia = new TiendaUsuario();
            membresia.setTienda(invitacion.getTienda());
            membresia.setUsuario(user);
            membresia.setRoles(invitacion.getRoles());
            membresia.setEstado("ACTIVO");
        }
        tiendaUsuarioRepository.save(membresia);

        // Generar token JWT contextual
        String jwtToken = jwtService.generateToken(user, invitacion.getTienda().getId(), invitacion.getRoles());

        log.info("Contraseña configurada con éxito por usuario invitado: {}", user.getEmail());

        return ResponseEntity.ok(Map.of(
                "token", jwtToken,
                "userId", user.getId(),
                "email", user.getEmail(),
                "nombre", user.getNombre(),
                "tiendaId", invitacion.getTienda().getId(),
                "tiendaNombre", invitacion.getTienda().getNombre(),
                "roles", invitacion.getRoles()
        ));
    }
}
