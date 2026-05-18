package com.tienda.backend.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "productos")
@Data
public class Producto {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nombre;

    private String descripcion;

    @Column(nullable = false)
    private Double precioCompra; // Cuánto te costó a ti

    @Column(nullable = false)
    private Double precioVenta;  // A cuánto lo vendes al público

    @Column(nullable = false)
    private Integer stock;

    private String categoria;

    @Column(unique = true, nullable = false)
    private String codigoBarras;

    private Boolean activo = true;
}