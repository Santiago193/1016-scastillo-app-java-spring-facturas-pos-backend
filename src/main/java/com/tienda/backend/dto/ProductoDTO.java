package com.tienda.backend.dto;

import lombok.Data;

@Data
public class ProductoDTO {
    private Long id;
    private String nombre;
    private String descripcion;
    private Double precioCompra;
    private Double precioVenta;
    private Integer stock;
    private String categoria;
    private String codigoBarras;
    private Boolean activo;
}