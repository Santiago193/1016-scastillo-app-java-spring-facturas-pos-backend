package com.tienda.backend.repository;

import com.tienda.backend.model.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProductoRepository extends JpaRepository<Producto, Long> {
    
    // Para el Admin: Ver todo (ya lo da JpaRepository con findAll)
    
    // Para el POS: Solo productos activos y con existencia
    List<Producto> findByActivoTrueAndStockGreaterThan(Integer stock);

    // Buscar por código de barras (Solo si está activo)
    Optional<Producto> findByCodigoBarrasAndActivoTrue(String codigoBarras);
}