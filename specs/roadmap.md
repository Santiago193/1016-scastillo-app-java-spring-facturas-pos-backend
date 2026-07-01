# Roadmap

> Línea base versionada · Estado al 2026-06-30
> Ordenado por: base técnica mínima, luego valor de negocio (mixto)

[ ] Fase 0 — Scaffolding: estructura base compilando, conectada a PostgreSQL y tests corriendo
[ ] Fase 1 — Autenticación: login email/password, Google OAuth, JWT con tiendaId y roles
[ ] Fase 2 — Gestión de tiendas y usuarios: CRUD de tiendas, invitaciones por email, asignación de roles
[ ] Fase 3 — Inventario POS: CRUD de productos, búsqueda por código de barras, control de stock por tienda
[ ] Fase 4 — Flujo de venta: registro de ventas, cálculo de totales, generación de comprobante
[ ] Fase 5 — Facturación electrónica SRI: firma XML XAdES-BES, envío SOAP, autorización y almacenamiento
[ ] Fase 6 — Cobertura de tests: tests de integración para controllers y servicios críticos

## Criterios de completitud por fase
Una fase se considera Done cuando:
1. La funcionalidad corre sin errores
2. Las reglas de negocio del alcance están cubiertas
3. El código fue revisado y aprobado por el desarrollador
