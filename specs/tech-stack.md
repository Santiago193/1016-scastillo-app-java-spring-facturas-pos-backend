# Tech Stack

> Decisiones tomadas al 2026-06-30
> Toda decisión fuera de este documento requiere
> actualizar este archivo primero — antes de implementar

## Principio guía
Usar el stack ya probado en el proyecto existente — sin introducir nuevas tecnologías en v1.

## Stack

### Backend (Spring Boot API)

| Área | Decisión | Justificación |
|------|----------|---------------|
| Lenguaje | Java 21 | LTS activo, records y pattern matching disponibles |
| Framework | Spring Boot 3.4.1 | Ya en uso, ecosistema maduro para REST + seguridad + JPA |
| Seguridad | Spring Security 6 + JWT (jjwt 0.11.5) | Auth stateless, roles por tienda embebidos en el token |
| OAuth | Google API Client 2.7.0 | Login con Google sin librerías adicionales |
| ORM | Spring Data JPA / Hibernate | Abstracción de queries, multi-tenant por tiendaId |
| Base de datos | PostgreSQL (localhost:5432, tienda_db) | Relacional, soporte JSON, confiable para transacciones POS |
| Facturación SRI | Bouncy Castle 1.78.1 + Spring WS + JAXB 4.0.5 | Firma XAdES-BES con .p12, SOAP al SRI Ecuador |
| Email | Spring Boot Mail (SMTP) | Invitaciones a usuarios por email |
| Testing | Spring Boot Test + Spring Security Test | Tests de integración para controllers y servicios |
| Build | Maven Wrapper (mvnw) | Ya configurado, sin dependencia de Maven local |

### Frontend (cliente Angular)

| Área | Decisión | Justificación |
|------|----------|---------------|
| Framework | Angular 21 | Cliente existente en localhost:4200 |
| Comunicación | HTTP REST + JWT Bearer | Stateless, CORS configurado en el backend |

## Fuera del stack — justificación explícita

| Tecnología | Razón de exclusión |
|------------|-------------------|
| GraphQL | Complejidad innecesaria para un CRUD + POS; REST es suficiente |
| Redis / caché | No hay requisitos de performance que lo justifiquen en v1 |
| Liquibase / Flyway | Se usa `ddl-auto=create` en dev; migraciones versionadas son trabajo post-v1 |
| Microservicios | El volumen y equipo no justifican la complejidad operacional |
| Docker / Kubernetes | Fuera del alcance de infraestructura para v1 |
| Swagger / OpenAPI | Identificado como deuda técnica — no se implementa en v1 |

## Arquitectura

```
Angular :4200
    │
    │  HTTP/REST  Authorization: Bearer JWT
    ▼
┌─────────────────────────────────────────┐
│  Spring Boot :8080                       │
│                                         │
│  JwtAuthenticationFilter                │
│      │                                  │
│  ┌───▼────────────────────────────────┐ │
│  │ Controllers                        │ │
│  │  /api/auth  /api/productos         │ │
│  │  /api/tiendas  /api/usuarios       │ │
│  │  /api/invitaciones                 │ │
│  └───────────────┬────────────────────┘ │
│                  │                      │
│  ┌───────────────▼────────────────────┐ │
│  │ Services + Repositories            │ │
│  └───────────────┬────────────────────┘ │
│                  │                      │
│  ┌───────────────▼────────────────────┐ │
│  │ billing: XML → Firma → SOAP SRI    │ │
│  └───────────────┬────────────────────┘ │
└──────────────────┼──────────────────────┘
                   │
          ┌────────▼────────┐        ┌──────────────┐
          │  PostgreSQL      │        │  SRI Ecuador  │
          │  :5432/tienda_db │        │  (SOAP WSDL)  │
          └─────────────────┘        └──────────────┘
```

## Hosting

| Entorno | Componente | Tecnología |
|---------|-----------|------------|
| Desarrollo | Backend | localhost:8080 (mvnw spring-boot:run) |
| Desarrollo | Frontend | localhost:4200 (ng serve) |
| Desarrollo | Base de datos | PostgreSQL local :5432 |
| Producción | Backend | A definir (VPS / cloud) |
| Producción | Base de datos | PostgreSQL (variable DB_PASSWORD) |
| Producción | SRI | Ambiente producción (ambienteSri=2) |
