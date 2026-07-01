# Requirements — Flujo de venta

> Rama: feat/2026-06-30-flujo-de-venta

## Objetivo
Permitir que un cajero registre una venta con uno o más productos, descuente el stock automáticamente y genere un comprobante en estado inicial, como base para la facturación electrónica SRI de la Fase 5.

## Alcance
- Endpoint `POST /api/ventas`: recibe lista de productos con cantidad, valida stock, descuenta inventario, persiste la venta y genera un `Comprobante` con estado `GENERADO`
- Endpoint `GET /api/ventas/{id}`: consulta una venta existente dentro del tenant activo
- Validaciones: lista vacía (400), producto no encontrado en la tienda (404), stock insuficiente (409)
- Cálculo de total = suma de (cantidad × precioVenta) por línea
- Número de comprobante secuencial por tienda en formato `001-001-000000001`
- Aislamiento multi-tenant: el `tiendaId` se extrae exclusivamente del JWT, nunca del body
- Toda la operación de venta (descuento de stock + persistencia) es atómica con `@Transactional`

## Fuera de alcance
- Firma digital XAdES-BES y envío SOAP al SRI (Fase 5)
- Datos del cliente en el comprobante (cédula, razón social, email) — Fase 5
- Cálculo de IVA y subtotales fiscales — Fase 5
- Devoluciones, anulaciones y notas de crédito — fuera de v1
- Descuentos por línea o por venta — fuera de v1
- Listado paginado de ventas — fuera de v1

## Decisiones técnicas
- Las entidades `Venta` y `LineaVenta` viven en el paquete `com.tienda.backend` (no en `billing`)
- `Venta` y `LineaVenta` referencian `tiendaId`, `usuarioId` y `productoId` como `Long` lógicos, sin FK cruzadas hacia otros módulos
- `Comprobante` del módulo `billing` se crea en esta fase solo con los campos mínimos: `tiendaId`, `tipo=FACTURA`, `estado=GENERADO`, `numeroComprobante`, `total`; los campos SRI (XML, firma, autorización) se completan en Fase 5
- DTOs de request y response como clases `@Data` en `com.tienda.backend.dto`
- Manejo de errores inline en el controller con `Map.of("error", "...")` — sin `@ControllerAdvice`
- `VentaService` contiene toda la lógica de negocio; el controller solo orquesta request/response

## Contexto relevante
- `Producto` tiene campo `stock` (Integer) y pertenece a una `Tienda` — la validación de tenencia usa `findByIdAndTiendaId()`
- `TiendaContextHolder.getTiendaId()` y `getUsuario()` proveen el contexto del JWT en cada request
- `Comprobante` ya existe en `com.tienda.billing.model` con su ciclo de vida (`EstadoComprobante`) y `ComprobanteRepository`
- Roles permitidos para registrar ventas: `POS` y `ADMIN` (verificar con `TiendaContextHolder.getRoles()`)

## Dependencias
- Fase 3 completada: entidad `Producto` con stock por tienda disponible en `ProductoRepository`
- Fase 1 completada: JWT con `tiendaId` y roles disponible en `TiendaContextHolder`
- Módulo `billing`: `Comprobante`, `ComprobanteRepository` y `EstadoComprobante` ya presentes
