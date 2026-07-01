# Validation — Flujo de venta

> Rama: feat/2026-06-30-flujo-de-venta

## Criterios de éxito

### Funcionales
- [ ] POST /api/ventas con líneas válidas retorna HTTP 201 con id de venta, total calculado y numeroComprobante
- [ ] El stock de cada producto se descuenta correctamente tras una venta exitosa
- [ ] Se crea un registro en `comprobantes` con estado `GENERADO` y el total de la venta
- [ ] POST /api/ventas con lista vacía retorna HTTP 400 con mensaje de error
- [ ] POST /api/ventas con productoId que no pertenece a la tienda retorna HTTP 404
- [ ] POST /api/ventas con cantidad mayor al stock disponible retorna HTTP 409 y el stock no se modifica
- [ ] GET /api/ventas/{id} retorna la venta correcta para el tenant activo
- [ ] GET /api/ventas/{id} con id de otra tienda retorna HTTP 404

### Técnicos
- [ ] `./mvnw clean install` compila sin errores
- [ ] `./mvnw test` pasa todos los tests (incluyendo los nuevos de integración)
- [ ] La operación de venta es atómica: si falla en cualquier punto no quedan datos parciales en BD
- [ ] El `tiendaId` usado en toda la operación proviene del JWT, nunca del body del request

### De integración
- [ ] Los endpoints existentes de `/api/productos` siguen funcionando sin regresiones
- [ ] El login y el flujo de autenticación no se ven afectados
- [ ] La tabla `comprobantes` existente no pierde datos previos con `ddl-auto=create` (verificar en dev)

## Pasos de validación manual

1. Levantar el servidor: `./mvnw spring-boot:run`
2. Hacer login con un usuario cajero y obtener el JWT: `POST /api/auth/login`
3. Con el JWT, registrar una venta válida: `POST /api/ventas` con 2 o más productos y cantidades menores al stock
4. Verificar que la respuesta incluye `id`, `total`, `numeroComprobante` y estado `GENERADO`
5. Consultar el stock de los productos vendidos en `GET /api/productos` y confirmar que bajó
6. Intentar registrar una venta con cantidad mayor al stock disponible — esperar HTTP 409
7. Intentar registrar una venta con lista de líneas vacía `[]` — esperar HTTP 400
8. Hacer `GET /api/ventas/{id}` con el id obtenido en el paso 3 — esperar los datos correctos
9. Ejecutar `./mvnw test` y confirmar que todos los tests pasan

## Definición de Done
Esta fase puede mergearse cuando:
- Todos los criterios funcionales están marcados ✅
- Todos los criterios técnicos están marcados ✅
- El desarrollador ejecutó los pasos de validación manual
- No hay regresiones en el sistema existente
