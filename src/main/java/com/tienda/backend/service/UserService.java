package com.tienda.backend.service;

import com.tienda.backend.dto.UserResponseDTO;
import com.tienda.backend.model.User;
import com.tienda.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    // Listar todos convertidos a DTO
    public List<UserResponseDTO> findAll() {
        return userRepository.findAll().stream()
                .map(u -> new UserResponseDTO(u.getId(), u.getUsername(), u.getRole()))
                .collect(Collectors.toList());
    }

    // Guardar nuevo usuario con clave encriptada
    public UserResponseDTO save(User user) {
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        User saved = userRepository.save(user);
        return new UserResponseDTO(saved.getId(), saved.getUsername(), saved.getRole());
    }

    // Actualizar usuario (maneja cambio opcional de clave)
    public UserResponseDTO update(Long id, User userDetails) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado con id: " + id));

        user.setUsername(userDetails.getUsername());
        user.setRole(userDetails.getRole());

        // Si el admin escribió algo en el campo de password, se encripta y actualiza
        if (userDetails.getPassword() != null && !userDetails.getPassword().trim().isEmpty()) {
            user.setPassword(passwordEncoder.encode(userDetails.getPassword()));
        }

        User updated = userRepository.save(user);
        return new UserResponseDTO(updated.getId(), updated.getUsername(), updated.getRole());
    }

    public void delete(Long id) {
        userRepository.deleteById(id);
    }
}