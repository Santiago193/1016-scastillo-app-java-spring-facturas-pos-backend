# Plan — Flujo de venta

> Rama: feat/2026-06-30-flujo-de-venta
> Fase: 4 del roadmap

## Grupos de tareas

### Grupo 1 — Modelo de dominio y persistencia
- [ ] Crear entidad `Venta` (id, tiendaId como Long lógico, usuarioId como Long lógico, fecha, total, estado)
- [ ] Crear entidad `LineaVenta` (id, venta ManyToOne, productoId como Long lógico, cantidad, precioUnitario, subtotal)
- [ ] Crear `VentaRepository` y `LineaVentaRepository` extendiendo `JpaRepository`
- [ ] Verificar que `ddl-auto=create` genera las tablas `ventas` y `lineas_venta` al arrancar

### Grupo 2 — Servicio de negocio
- [ ] Crear `VentaService` con método `registrarVenta(Long tiendaId, Long usuarioId, List<LineaVentaRequest>)` anotado con `@Transactional`
- [ ] Validar que la lista de líneas no esté vacía — retornar error si lo está
- [ ] Validar que cada `productoId` existe y pertenece a la tienda activa
- [ ] Validar stock suficiente por cada línea antes de descontar
- [ ] Descontar stock de cada `Producto` dentro de la misma transacción
- [ ] Calcular total = suma de (cantidad × precioVenta) por línea
- [ ] Crear y persistir `Venta` + sus `LineaVenta` en la misma transacción
- [ ] Crear registro `Comprobante` (del módulo billing) con estado `GENERADO` y `numeroComprobante` secuencial por tienda

### Grupo 3 — API REST
- [ ] Crear `RegistrarVentaRequest` (@Data) con `List<LineaRequest>` donde `LineaRequest` tiene `productoId` y `cantidad`
- [ ] Crear `VentaResponse` (@Data) con id, total, fecha, estado, numeroComprobante y lista de líneas
- [ ] Crear `VentaController` con `POST /api/ventas` que llama a `VentaService.registrarVenta()`
- [ ] Aplicar patrón multi-tenant: leer `tiendaId` desde `TiendaContextHolder` (nunca del body)
- [ ] Manejar errores inline con `Map.of("error", "...")` y códigos HTTP apropiados (400, 404, 409)
- [ ] Agregar `GET /api/ventas/{id}` para consultar una venta por ID dentro del tenant actual
- [ ] Registrar eventos clave con `Logger` (venta registrada, errores inesperados)

### Grupo 4 — Tests de integración
- [ ] Test: `POST /api/ventas` con líneas válidas → HTTP 201, stock descontado, comprobante en estado GENERADO
- [ ] Test: línea con stock insuficiente → HTTP 409, stock sin modificar (rollback verificado)
- [ ] Test: `productoId` que no pertenece a la tienda → HTTP 404
- [ ] Test: lista de líneas vacía → HTTP 400
- [ ] Test: `GET /api/ventas/{id}` de otra tienda → HTTP 404 (aislamiento multi-tenant)
