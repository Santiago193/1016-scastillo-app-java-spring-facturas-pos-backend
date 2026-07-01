# Mission

> Línea base versionada · Estado al 2026-06-30

## ¿Qué es este sistema?

Plataforma POS (Point of Sale) multi-tienda con facturación electrónica integrada al SRI Ecuador. Permite a negocios retail gestionar su inventario, procesar ventas en caja y emitir comprobantes electrónicos válidos fiscalmente, todo desde una API REST consumida por un frontend web. Cada tienda opera como tenant aislado con sus propios productos, usuarios y roles.

## Usuarios

| Usuario | Tarea específica | Necesidad principal |
|---------|-----------------|---------------------|
| Administrador de tienda | Configurar tienda, gestionar productos e invitar empleados | Control total del negocio y del acceso |
| Cajero / Empleado POS | Registrar ventas, buscar productos por código de barras y emitir facturas | Operar el punto de venta de forma rápida y sin errores |

## Problema que resuelve

- Elimina el registro manual de ventas y la emisión de facturas en papel, reemplazándolos con un flujo digital validado por el SRI en tiempo real
- Centraliza el inventario por tienda evitando errores de stock y duplicados de códigos de barras entre sucursales
- Automatiza la incorporación de empleados mediante invitaciones por email con roles predefinidos, sin gestión manual de accesos

## Alcance v1

- Autenticación con email/password y Google OAuth, con roles por tienda (ADMIN, POS)
- Gestión de productos por tienda: crear, editar, buscar por código de barras, control de stock
- Flujo de venta en POS: selección de productos, cálculo de totales, emisión de comprobante electrónico al SRI
- Facturación electrónica: generación de XML, firma digital XAdES-BES con certificado .p12, envío SOAP al SRI y almacenamiento del comprobante autorizado
- Gestión de usuarios y tiendas: invitaciones por email, asignación de roles, activación/desactivación

## Fuera de alcance — v1

- Reportes, analytics, dashboards y exportaciones (PDF, Excel, etc.)
- Notas de crédito, notas de débito, retenciones y liquidaciones de compra (solo facturas en v1)
- Recuperación de contraseña y autenticación de dos factores
- Integración con sistemas contables externos (Odoo, SII, etc.)
- Aplicación móvil nativa
