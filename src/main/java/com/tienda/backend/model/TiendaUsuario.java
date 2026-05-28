package com.tienda.backend.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "tienda_usuario")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TiendaUsuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tienda_id", nullable = false)
    private Tienda tienda;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private User usuario;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "tienda_usuario_roles", joinColumns = @JoinColumn(name = "tienda_usuario_id"))
    @Column(name = "rol")
    private List<String> roles = new ArrayList<>(); // "ADMIN", "POS", "INVENTARIO", "REPORTES"

    @Column(nullable = false)
    private String estado = "ACTIVO"; // "PENDIENTE", "ACTIVO"

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}
