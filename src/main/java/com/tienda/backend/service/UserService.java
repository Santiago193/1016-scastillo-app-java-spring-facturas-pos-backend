package com.tienda.backend.service;

import com.tienda.backend.dto.UserResponseDTO;
import com.tienda.backend.model.Tienda;
import com.tienda.backend.model.TiendaUsuario;
import com.tienda.backend.model.User;
import com.tienda.backend.repository.TiendaRepository;
import com.tienda.backend.repository.TiendaUsuarioRepository;
import com.tienda.backend.repository.UserRepository;
import com.tienda.backend.security.TiendaContextHolder;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final TiendaRepository tiendaRepository;
    private final TiendaUsuarioRepository tiendaUsuarioRepository;
    private final PasswordEncoder passwordEncoder;

    // Listar todos los usuarios convertidos a DTO de SU tienda
    public List<UserResponseDTO> findAll() {
        Long tiendaId = TiendaContextHolder.getTiendaId();
        if (tiendaId == null) {
            return List.of();
        }

        List<TiendaUsuario> membresias = tiendaUsuarioRepository.findByTiendaId(tiendaId);
        return membresias.stream()
                .map(m -> new UserResponseDTO(
                        m.getUsuario().getId(),
                        m.getUsuario().getEmail(),
                        String.join(",", m.getRoles())
                ))
                .collect(Collectors.toList());
    }

    // Guardar nuevo usuario asociado a la tienda del admin (con rol POS por defecto si no se define)
    public UserResponseDTO save(User user) {
        Long tiendaId = TiendaContextHolder.getTiendaId();
        if (tiendaId == null) {
            throw new RuntimeException("No hay una tienda activa en la sesión");
        }

        // Cargar Tienda
        Tienda tienda = tiendaRepository.findById(tiendaId)
                .orElseThrow(() -> new RuntimeException("Tienda no encontrada"));

        // Encriptar password
        if (user.getPassword() != null) {
            user.setPassword(passwordEncoder.encode(user.getPassword()));
        }
        user.setActivo(true);
        User savedUser = userRepository.save(user);

        // Crear membresía en la tienda del admin con rol EMPLEADO/POS
        TiendaUsuario membresia = new TiendaUsuario();
        membresia.setTienda(tienda);
        membresia.setUsuario(savedUser);
        membresia.setRoles(List.of("POS"));
        membresia.setEstado("ACTIVO");
        tiendaUsuarioRepository.save(membresia);

        return new UserResponseDTO(savedUser.getId(), savedUser.getEmail(), "POS");
    }

    // Actualizar usuario de la tienda
    public UserResponseDTO update(Long id, User userDetails) {
        Long tiendaId = TiendaContextHolder.getTiendaId();
        if (tiendaId == null) {
            throw new RuntimeException("No hay una tienda activa en la sesión");
        }

        // Validar que el usuario pertenece a la tienda actual
        TiendaUsuario membresia = tiendaUsuarioRepository.findByTiendaIdAndUsuarioId(tiendaId, id)
                .orElseThrow(() -> new RuntimeException("El usuario no pertenece a esta tienda"));

        User user = membresia.getUsuario();
        user.setEmail(userDetails.getEmail());
        if (userDetails.getNombre() != null) {
            user.setNombre(userDetails.getNombre());
        }

        if (userDetails.getPassword() != null && !userDetails.getPassword().trim().isEmpty()) {
            user.setPassword(passwordEncoder.encode(userDetails.getPassword()));
        }

        User updated = userRepository.save(user);
        return new UserResponseDTO(updated.getId(), updated.getEmail(), String.join(",", membresia.getRoles()));
    }

    // Eliminar relación de usuario con la tienda
    public void delete(Long id) {
        Long tiendaId = TiendaContextHolder.getTiendaId();
        if (tiendaId == null) {
            throw new RuntimeException("No hay una tienda activa en la sesión");
        }

        Optional<TiendaUsuario> membresiaOpt = tiendaUsuarioRepository.findByTiendaIdAndUsuarioId(tiendaId, id);
        membresiaOpt.ifPresent(tiendaUsuarioRepository::delete);
    }
}