package com.tienda.backend.controller;

import com.tienda.backend.model.Producto;
import com.tienda.backend.repository.ProductoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/productos")
@CrossOrigin(origins = "http://localhost:4200")
public class ProductoController {

    @Autowired
    private ProductoRepository productoRepository;

    // GET: Listar todos los productos (Para la tabla de Inventario del Admin)
    @GetMapping
    public List<Producto> listarTodo() {
        return productoRepository.findAll();
    }

    // GET: Buscar un producto por ID
    @GetMapping("/{id}")
    public ResponseEntity<Producto> obtenerPorId(@PathVariable Long id) {
        return productoRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // PUT: Editar producto completo (Precios, Stock, Nombre, Estado)
    @PutMapping("/{id}")
    public ResponseEntity<Producto> actualizar(@PathVariable Long id, @RequestBody Producto detalles) {
        return productoRepository.findById(id)
                .map(producto -> {
                    producto.setNombre(detalles.getNombre());
                    producto.setDescripcion(detalles.getDescripcion());
                    producto.setPrecioCompra(detalles.getPrecioCompra()); // Actualizado
                    producto.setPrecioVenta(detalles.getPrecioVenta());   // Actualizado
                    producto.setStock(detalles.getStock());
                    producto.setCategoria(detalles.getCategoria());
                    producto.setCodigoBarras(detalles.getCodigoBarras());
                    producto.setActivo(detalles.getActivo()); // Borrado lógico (0 o 1)
                    
                    Producto actualizado = productoRepository.save(producto);
                    return ResponseEntity.ok(actualizado);
                })
                .orElse(ResponseEntity.notFound().build());
    }
}