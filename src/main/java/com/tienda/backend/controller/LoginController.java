package com.tienda.backend.controller;

import com.tienda.backend.model.User; // Asegúrate de que la ruta sea correcta
import com.tienda.backend.repository.UserRepository;
import com.tienda.backend.security.JwtService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class LoginController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    // 1. IMPORTANTE: Usar el AuthenticationManager es la forma "Spring" de hacerlo
    @Autowired
    private AuthenticationManager authenticationManager;

    @PostMapping("/login")
public ResponseEntity<?> login(@RequestBody Map<String, String> credentials) {
    // --- PASO 1: DEPURACIÓN CRÍTICA ---
    // Esto te dirá en la consola si Angular está enviando "username", "user", "email", etc.
    System.out.println(">>> LOGIN ATTEMPT RECV: " + credentials);

    String username = credentials.get("username"); 
    String password = credentials.get("password");

    // Validar que no lleguen nulos antes de procesar
    if (username == null || password == null) {
        System.out.println(">>> ERROR: Los campos 'username' o 'password' llegaron NULOS");
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("error", "Los campos 'username' y 'password' son obligatorios en el JSON"));
    }

    try {
        // --- PASO 2: AUTENTICACIÓN OFICIAL ---
        // Spring buscará al usuario en la BD (SELECT) y comparará el hash de la clave
        authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(username, password)
        );

        // --- PASO 3: GENERACIÓN DE RESPUESTA ---
        // Si el código llega aquí, es porque la contraseña fue CORRECTA
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado post-auth"));

        String token = jwtService.generateToken(user);

        System.out.println(">>> LOGIN EXITOSO para: " + username);

        return ResponseEntity.ok(Map.of(
            "id", user.getId(),
            "username", user.getUsername(),
            "role", user.getRole(),
            "token", token
        ));

    } catch (org.springframework.security.authentication.BadCredentialsException e) {
        System.out.println(">>> ERROR: Contraseña incorrecta para el usuario: " + username);
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("error", "Credenciales inválidas"));
    } catch (Exception e) {
        System.out.println(">>> ERROR INESPERADO: " + e.getMessage());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", "Error interno en el servidor"));
    }
}
    
}