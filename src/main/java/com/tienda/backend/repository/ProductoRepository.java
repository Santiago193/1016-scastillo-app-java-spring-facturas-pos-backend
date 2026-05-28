package com.tienda.backend.repository;

import com.tienda.backend.model.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProductoRepository extends JpaRepository<Producto, Long> {
    
    // Para el Admin de la tienda: Ver todos los productos de SU tienda
    List<Producto> findByTiendaId(Long tiendaId);

    // Buscar un producto por ID dentro de una tienda específica
    Optional<Producto> findByIdAndTiendaId(Long id, Long tiendaId);
    
    // Para el POS de la tienda: Solo productos activos y con existencia de SU tienda
    List<Producto> findByTiendaIdAndActivoTrueAndStockGreaterThan(Long tiendaId, Integer stock);

    // Buscar por código de barras y tienda (Solo si está activo)
    Optional<Producto> findByTiendaIdAndCodigoBarrasAndActivoTrue(Long tiendaId, String codigoBarras);
}