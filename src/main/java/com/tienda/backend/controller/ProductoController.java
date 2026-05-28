package com.tienda.backend.controller;

import com.tienda.backend.model.Producto;
import com.tienda.backend.model.Tienda;
import com.tienda.backend.repository.ProductoRepository;
import com.tienda.backend.repository.TiendaRepository;
import com.tienda.backend.security.TiendaContextHolder;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/productos")
@RequiredArgsConstructor
public class ProductoController {

    private final ProductoRepository productoRepository;
    private final TiendaRepository tiendaRepository;

    private boolean tienePermisoEscritura() {
        List<String> roles = TiendaContextHolder.getRoles();
        return roles != null && (roles.contains("ADMIN") || roles.contains("INVENTARIO"));
    }

    // GET: Listar todos los productos de la tienda actual (para Inventario o POS)
    @GetMapping
    public ResponseEntity<?> listarTodo() {
        Long tiendaId = TiendaContextHolder.getTiendaId();
        if (tiendaId == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "No hay una tienda seleccionada en tu sesión"));
        }
        
        List<Producto> productos = productoRepository.findByTiendaId(tiendaId);
        return ResponseEntity.ok(productos);
    }

    // GET: Listar solo productos activos y en stock de la tienda actual (específico para el POS)
    @GetMapping("/pos")
    public ResponseEntity<?> listarActivosYConStock() {
        Long tiendaId = TiendaContextHolder.getTiendaId();
        if (tiendaId == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "No hay una tienda seleccionada en tu sesión"));
        }

        List<Producto> productos = productoRepository.findByTiendaIdAndActivoTrueAndStockGreaterThan(tiendaId, 0);
        return ResponseEntity.ok(productos);
    }

    // GET: Buscar un producto por ID dentro de la tienda actual
    @GetMapping("/{id}")
    public ResponseEntity<?> obtenerPorId(@PathVariable Long id) {
        Long tiendaId = TiendaContextHolder.getTiendaId();
        if (tiendaId == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "No hay una tienda seleccionada en tu sesión"));
        }

        return productoRepository.findByIdAndTiendaId(id, tiendaId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).body((Producto) null));
    }

    // GET: Buscar por código de barras (específico para el lector de código de barras del POS)
    @GetMapping("/scanner/{codigoBarras}")
    public ResponseEntity<?> obtenerPorCodigoBarras(@PathVariable String codigoBarras) {
        Long tiendaId = TiendaContextHolder.getTiendaId();
        if (tiendaId == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "No hay una tienda seleccionada en tu sesión"));
        }

        return productoRepository.findByTiendaIdAndCodigoBarrasAndActivoTrue(tiendaId, codigoBarras)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).body((Producto) null));
    }

    // POST: Crear un nuevo producto en la tienda actual (ADMIN o INVENTARIO)
    @PostMapping
    public ResponseEntity<?> crear(@RequestBody Producto producto) {
        Long tiendaId = TiendaContextHolder.getTiendaId();
        if (tiendaId == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "No hay una tienda seleccionada en tu sesión"));
        }

        if (!tienePermisoEscritura()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "No tienes permisos de Administrador o Inventario para agregar productos"));
        }

        Tienda tienda = tiendaRepository.findById(tiendaId)
                .orElseThrow(() -> new RuntimeException("Tienda no encontrada"));

        producto.setTienda(tienda);
        Producto guardado = productoRepository.save(producto);
        return ResponseEntity.status(HttpStatus.CREATED).body(guardado);
    }

    // PUT: Editar producto completo dentro de la tienda actual (ADMIN o INVENTARIO)
    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(@PathVariable Long id, @RequestBody Producto detalles) {
        Long tiendaId = TiendaContextHolder.getTiendaId();
        if (tiendaId == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "No hay una tienda seleccionada en tu sesión"));
        }

        if (!tienePermisoEscritura()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "No tienes permisos de Administrador o Inventario para editar productos"));
        }

        return productoRepository.findByIdAndTiendaId(id, tiendaId)
                .map(producto -> {
                    producto.setNombre(detalles.getNombre());
                    producto.setDescripcion(detalles.getDescripcion());
                    producto.setPrecioCompra(detalles.getPrecioCompra());
                    producto.setPrecioVenta(detalles.getPrecioVenta());
                    producto.setStock(detalles.getStock());
                    producto.setCategoria(detalles.getCategoria());
                    producto.setCodigoBarras(detalles.getCodigoBarras());
                    producto.setActivo(detalles.getActivo());
                    return ResponseEntity.ok(productoRepository.save(producto));
                })
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).body((Producto) null));
    }
}