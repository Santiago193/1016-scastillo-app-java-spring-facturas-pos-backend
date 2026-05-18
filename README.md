# 🛒 Tienda Backend — REST API & Security Server

> A robust **REST API** built with **Spring Boot 3.4** and **Spring Security 6**, serving as the backend for a retail Point of Sale (POS) and Invoicing system. Features **JWT authentication**, **role-based access control**, **BCrypt password hashing**, and full **CRUD operations** for products and users. Designed for retail stores in Ecuador.

---

## 📑 Table of Contents

- [Overview](#overview)
- [Tech Stack](#tech-stack)
- [Architecture](#architecture)
- [Security](#security)
  - [Authentication Flow](#authentication-flow)
  - [JWT Implementation](#jwt-implementation)
  - [Role-Based Access Control](#role-based-access-control)
  - [CORS Configuration](#cors-configuration)
- [API Reference](#api-reference)
  - [Authentication](#authentication)
  - [Products (Productos)](#products-productos)
  - [Users (Usuarios)](#users-usuarios)
- [Data Models](#data-models)
  - [User Entity](#user-entity)
  - [Product Entity](#product-entity)
  - [DTOs](#dtos)
- [Project Structure](#project-structure)
- [Database](#database)
- [Getting Started](#getting-started)
- [Environment Configuration](#environment-configuration)
- [Features — Roadmap](#features--roadmap)
- [Contributing](#contributing)
- [License](#license)

---

## Overview

**Tienda Backend** is the server-side application for a comprehensive retail management system. It exposes a RESTful API consumed by an **Angular 21** frontend and provides secure, role-based access to business operations.

| Capability              | Description                                                    |
| ----------------------- | -------------------------------------------------------------- |
| **Authentication**      | JWT-based login with BCrypt password hashing                   |
| **Authorization**       | Role-based access control (ADMIN / EMPLEADO)                   |
| **Product Management**  | Full inventory CRUD with barcode support and logical deletion   |
| **User Management**     | Admin-only CRUD with encrypted password handling               |
| **Data Seeding**        | Automatic admin user creation on first startup                 |
| **CORS Support**        | Pre-configured for Angular dev server (`localhost:4200`)        |

---

## Tech Stack

| Technology            | Version    | Purpose                                    |
| --------------------- | ---------- | ------------------------------------------ |
| Java                  | 21         | Programming language (LTS)                 |
| Spring Boot           | 3.4.1      | Core framework & auto-configuration        |
| Spring Security       | 6.x        | Authentication & authorization framework   |
| Spring Data JPA       | 3.x        | ORM & database abstraction layer           |
| PostgreSQL            | —          | Relational database (runtime)              |
| JJWT (io.jsonwebtoken)| 0.11.5     | JWT token generation & validation          |
| Lombok                | —          | Boilerplate code reduction                 |
| Maven                 | —          | Dependency management & build tool         |
| JUnit 5               | —          | Unit & integration testing framework       |

---

## Architecture

```
┌──────────────────────────────────────────────────────────────────┐
│                        CLIENT (Angular)                          │
│                    http://localhost:4200                          │
└──────────────────────┬───────────────────────────────────────────┘
                       │ HTTP + Bearer Token
                       ▼
┌──────────────────────────────────────────────────────────────────┐
│                     SPRING BOOT APPLICATION                      │
│                    http://localhost:8080/api                      │
│                                                                  │
│  ┌────────────────────────────────────────────────────────────┐  │
│  │                    SECURITY LAYER                          │  │
│  │  ┌──────────────┐   ┌──────────────┐   ┌──────────────┐   │  │
│  │  │  CORS Filter │ → │  JWT Filter  │ → │  Security    │   │  │
│  │  │  (WebConfig) │   │  (OncePerReq)│   │  FilterChain │   │  │
│  │  └──────────────┘   └──────────────┘   └──────────────┘   │  │
│  └────────────────────────────────────────────────────────────┘  │
│                                                                  │
│  ┌────────────────────────────────────────────────────────────┐  │
│  │                   CONTROLLER LAYER                         │  │
│  │  ┌────────────┐  ┌──────────────────┐  ┌──────────────┐   │  │
│  │  │   Login    │  │    Producto      │  │    User      │   │  │
│  │  │ Controller │  │   Controller     │  │  Controller  │   │  │
│  │  │  (public)  │  │ (authenticated)  │  │ (ADMIN only) │   │  │
│  │  └────────────┘  └──────────────────┘  └──────────────┘   │  │
│  └────────────────────────────────────────────────────────────┘  │
│                                                                  │
│  ┌────────────────────────────────────────────────────────────┐  │
│  │                    SERVICE LAYER                           │  │
│  │  ┌────────────┐  ┌──────────────────┐  ┌──────────────┐   │  │
│  │  │ JwtService │  │ UserDetailsServ. │  │ UserService  │   │  │
│  │  └────────────┘  └──────────────────┘  └──────────────┘   │  │
│  └────────────────────────────────────────────────────────────┘  │
│                                                                  │
│  ┌────────────────────────────────────────────────────────────┐  │
│  │                  REPOSITORY LAYER (JPA)                    │  │
│  │  ┌──────────────────┐       ┌──────────────────┐          │  │
│  │  │ ProductoRepository│       │  UserRepository  │          │  │
│  │  └──────────────────┘       └──────────────────┘          │  │
│  └────────────────────────────────────────────────────────────┘  │
│                                                                  │
└──────────────────────┬───────────────────────────────────────────┘
                       │ JDBC
                       ▼
              ┌──────────────────┐
              │   PostgreSQL     │
              │   tienda_db      │
              └──────────────────┘
```

The backend follows a **layered architecture** pattern:

1. **Security Layer** — CORS filtering, JWT validation, and route-level authorization.
2. **Controller Layer** — REST endpoints that receive HTTP requests and delegate to services.
3. **Service Layer** — Business logic, password encoding, and DTO mapping.
4. **Repository Layer** — Spring Data JPA interfaces for database interaction.

---

## Security

### Authentication Flow

```
┌────────┐          ┌───────────┐          ┌──────────┐          ┌────────┐
│ Client │          │  Login    │          │  Auth    │          │  JWT   │
│        │          │ Controller│          │ Manager  │          │ Service│
└───┬────┘          └─────┬─────┘          └────┬─────┘          └───┬────┘
    │  POST /api/login    │                     │                    │
    │  {username,password} │                     │                    │
    │────────────────────►│                     │                    │
    │                     │  authenticate()     │                    │
    │                     │────────────────────►│                    │
    │                     │                     │ loadUserByUsername()│
    │                     │                     │ + BCrypt compare   │
    │                     │                     │                    │
    │                     │  ✅ Authenticated    │                    │
    │                     │◄────────────────────│                    │
    │                     │                     │  generateToken()   │
    │                     │────────────────────────────────────────►│
    │                     │                     │                    │
    │                     │◄────────────────────────────────────────│
    │  {id, username,     │                     │     JWT token      │
    │   role, token}      │                     │                    │
    │◄────────────────────│                     │                    │
```

### JWT Implementation

| Parameter           | Value                          | Description                              |
| ------------------- | ------------------------------ | ---------------------------------------- |
| **Algorithm**       | HS256                          | HMAC with SHA-256 signing                |
| **Expiration**      | 24 hours (86,400,000 ms)       | Token validity duration                  |
| **Subject**         | `username`                     | User identifier stored in the token      |
| **Key Generation**  | `Keys.secretKeyFor(HS256)`     | Cryptographically secure key             |
| **Filter**          | `OncePerRequestFilter`         | Validates token on every request         |
| **Exclusion**       | `/api/login`                   | Login endpoint bypasses JWT filter       |

> ⚠️ **Note:** The signing key is generated at runtime using `Keys.secretKeyFor()`. This means all issued tokens are **invalidated when the server restarts**. See [Roadmap](#features--roadmap) for planned improvements.

### Role-Based Access Control

The security filter chain defines access rules per endpoint pattern:

| Endpoint Pattern      | Access Level      | Description                              |
| --------------------- | ----------------- | ---------------------------------------- |
| `/api/login/**`       | 🔓 Public         | Open to all — no authentication needed   |
| `/api/users/**`       | 🔐 `ROLE_ADMIN`   | Admin-only — requires ADMIN role in JWT  |
| `/**` (all others)    | 🔒 Authenticated  | Any valid JWT — both ADMIN and EMPLEADO  |

The `User` entity implements Spring Security's `UserDetails` interface and maps the `role` field to `ROLE_<role>` authorities using the `SimpleGrantedAuthority` convention.

### CORS Configuration

CORS is configured in **two layers** for full compatibility:

| Layer                | Class              | Purpose                                   |
| -------------------- | ------------------ | ----------------------------------------- |
| **Spring Security**  | `SecurityConfig`   | `CorsConfigurationSource` bean for the security filter chain |
| **Spring MVC**       | `WebConfig`        | `WebMvcConfigurer` for non-security endpoints |

**Allowed configuration:**

| Setting              | Value                                              |
| -------------------- | -------------------------------------------------- |
| Allowed Origins      | `http://localhost:4200`                             |
| Allowed Methods      | `GET`, `POST`, `PUT`, `DELETE`, `OPTIONS`           |
| Allowed Headers      | `Authorization`, `Content-Type`, `X-Requested-With` |
| Allow Credentials    | `true`                                             |

---

## API Reference

Base URL: `http://localhost:8080/api`

### Authentication

#### `POST /api/login`

Authenticates a user and returns a JWT token.

**Request Body:**
```json
{
  "username": "admin",
  "password": "1234"
}
```

**Success Response (`200 OK`):**
```json
{
  "id": 1,
  "username": "admin",
  "role": "ADMIN",
  "token": "eyJhbGciOiJIUzI1NiJ9..."
}
```

**Error Responses:**

| Status | Condition                             | Response Body                                                        |
| ------ | ------------------------------------- | -------------------------------------------------------------------- |
| `400`  | Missing `username` or `password`      | `{"error": "Los campos 'username' y 'password' son obligatorios..."}`|
| `401`  | Invalid credentials                   | `{"error": "Credenciales inválidas"}`                                |
| `500`  | Unexpected server error               | `{"error": "Error interno en el servidor"}`                          |

---

### Products (Productos)

> 🔒 All product endpoints require a valid JWT in the `Authorization: Bearer <token>` header.

#### `GET /api/productos`

Returns all products in the database.

**Response (`200 OK`):**
```json
[
  {
    "id": 1,
    "nombre": "Arroz Conejo 1kg",
    "descripcion": "Arroz de grano largo",
    "precioCompra": 0.85,
    "precioVenta": 1.10,
    "stock": 150,
    "categoria": "Abarrotes",
    "codigoBarras": "7861000123456",
    "activo": true
  }
]
```

#### `GET /api/productos/{id}`

Returns a single product by its ID.

| Status | Condition           |
| ------ | ------------------- |
| `200`  | Product found       |
| `404`  | Product not found   |

#### `PUT /api/productos/{id}`

Updates an existing product. All fields are replaced.

**Request Body:**
```json
{
  "nombre": "Arroz Conejo 1kg",
  "descripcion": "Arroz de grano largo premium",
  "precioCompra": 0.90,
  "precioVenta": 1.25,
  "stock": 200,
  "categoria": "Abarrotes",
  "codigoBarras": "7861000123456",
  "activo": true
}
```

| Status | Condition           |
| ------ | ------------------- |
| `200`  | Product updated     |
| `404`  | Product not found   |

<!-- TODO: Add POST /api/productos endpoint for product creation -->
<!-- TODO: Add DELETE /api/productos/{id} endpoint (or soft delete toggle) -->
<!-- TODO: Add GET /api/productos/activos for POS-only queries (active + in stock) -->
<!-- TODO: Add GET /api/productos/barcode/{code} for barcode scanning -->

---

### Users (Usuarios)

> 🔐 All user endpoints require a valid JWT **with `ROLE_ADMIN`** authority.

#### `GET /api/users`

Returns all users (passwords excluded via DTO).

**Response (`200 OK`):**
```json
[
  {
    "id": 1,
    "username": "admin",
    "role": "ADMIN"
  },
  {
    "id": 2,
    "username": "cajero1",
    "role": "EMPLEADO"
  }
]
```

#### `POST /api/users`

Creates a new user. Password is automatically hashed with BCrypt before storage.

**Request Body:**
```json
{
  "username": "cajero2",
  "password": "securePass123",
  "role": "EMPLEADO"
}
```

**Response (`200 OK`):**
```json
{
  "id": 3,
  "username": "cajero2",
  "role": "EMPLEADO"
}
```

#### `PUT /api/users/{id}`

Updates an existing user. If `password` is provided and non-empty, it will be re-hashed.

**Request Body:**
```json
{
  "username": "cajero2_updated",
  "password": "newPassword456",
  "role": "ADMIN"
}
```

> 💡 **Tip:** To update only the username or role without changing the password, send `password` as `null` or an empty string.

#### `DELETE /api/users/{id}`

Permanently deletes a user.

| Status | Condition          |
| ------ | ------------------ |
| `204`  | User deleted       |

<!-- TODO: Add validation to prevent deleting the last ADMIN user -->
<!-- TODO: Add pagination support for large user lists -->

---

## Data Models

### User Entity

**Table:** `usuarios`

| Column     | Type          | Constraints                  | Description                    |
| ---------- | ------------- | ---------------------------- | ------------------------------ |
| `id`       | `BIGINT`      | PK, Auto-increment           | Unique identifier              |
| `username` | `VARCHAR`     | UNIQUE, NOT NULL             | Login username                 |
| `password` | `VARCHAR`     | NOT NULL                     | BCrypt-hashed password         |
| `role`     | `VARCHAR`     | NOT NULL                     | `"ADMIN"` or `"EMPLEADO"`     |

The `User` entity implements `UserDetails` (Spring Security), providing:
- `getAuthorities()` → Returns `ROLE_<role>` as a `SimpleGrantedAuthority`
- `isAccountNonExpired()` → Always `true`
- `isAccountNonLocked()` → Always `true`
- `isCredentialsNonExpired()` → Always `true`
- `isEnabled()` → Always `true`

### Product Entity

**Table:** `productos`

| Column         | Type          | Constraints                  | Description                         |
| -------------- | ------------- | ---------------------------- | ----------------------------------- |
| `id`           | `BIGINT`      | PK, Auto-increment           | Unique identifier                   |
| `nombre`       | `VARCHAR`     | NOT NULL                     | Product name                        |
| `descripcion`  | `VARCHAR`     | —                            | Product description                 |
| `precioCompra` | `DOUBLE`      | NOT NULL                     | Purchase/cost price                 |
| `precioVenta`  | `DOUBLE`      | NOT NULL                     | Selling price to the public         |
| `stock`        | `INTEGER`     | NOT NULL                     | Current stock quantity              |
| `categoria`    | `VARCHAR`     | —                            | Product category                    |
| `codigoBarras` | `VARCHAR`     | UNIQUE, NOT NULL             | Barcode identifier                  |
| `activo`       | `BOOLEAN`     | Default `true`               | Logical deletion flag               |

### DTOs

#### `UserResponseDTO`
Used to return user data **without the password hash**:

```java
{
  Long id,
  String username,
  String role
}
```

#### `ProductoDTO`
Available for future use — mirrors the `Producto` entity fields for data transfer:

```java
{
  Long id, String nombre, String descripcion,
  Double precioCompra, Double precioVenta,
  Integer stock, String categoria,
  String codigoBarras, Boolean activo
}
```

---

## Project Structure

```
src/
├── main/
│   ├── java/com/tienda/backend/
│   │   ├── BackendApplication.java          # 🚀 Spring Boot entry point
│   │   ├── DataInitializer.java             # 🌱 Seeds default ADMIN user on first run
│   │   │
│   │   ├── config/
│   │   │   ├── ApplicationConfig.java       # ⚙️ Beans: UserDetailsService, AuthProvider, PasswordEncoder
│   │   │   ├── SecurityConfig.java          # 🔐 Security filter chain, CORS, route authorization
│   │   │   └── WebConfig.java               # 🌐 MVC-level CORS mapping
│   │   │
│   │   ├── controller/
│   │   │   ├── LoginController.java         # 🔑 POST /api/login — authentication endpoint
│   │   │   ├── ProductoController.java      # 📦 GET, PUT /api/productos — product operations
│   │   │   └── UserController.java          # 👤 CRUD /api/users — admin-only user management
│   │   │
│   │   ├── dto/
│   │   │   ├── ProductoDTO.java             # 📋 Product data transfer object
│   │   │   └── UserResponseDTO.java         # 📋 User response (excludes password)
│   │   │
│   │   ├── model/
│   │   │   ├── Producto.java                # 🗃️ JPA entity → `productos` table
│   │   │   └── User.java                    # 🗃️ JPA entity → `usuarios` table (implements UserDetails)
│   │   │
│   │   ├── repository/
│   │   │   ├── ProductoRepository.java      # 🔍 JPA queries: findAll, findByBarcode, findActive
│   │   │   └── UserRepository.java          # 🔍 JPA queries: findByUsername
│   │   │
│   │   ├── security/
│   │   │   ├── JwtAuthenticationFilter.java # 🛡️ OncePerRequestFilter — validates Bearer tokens
│   │   │   └── JwtService.java              # 🔧 Token generation, extraction, validation
│   │   │
│   │   └── service/
│   │       ├── UserDetailsServiceImpl.java  # 🔌 Spring Security UserDetailsService implementation
│   │       └── UserService.java             # 💼 User business logic (CRUD + password encoding)
│   │
│   └── resources/
│       └── application.properties           # 📝 Database & JPA configuration
│
└── test/
    └── java/com/tienda/backend/
        └── BackendApplicationTests.java     # ✅ Application context loading test
```

---

## Database

### Engine

| Property      | Value             |
| ------------- | ----------------- |
| Database      | PostgreSQL        |
| Database Name | `tienda_db`       |
| Host          | `localhost`       |
| Port          | `5432`            |
| DDL Strategy  | `update` (auto)   |

### Schema Generation

Hibernate generates and updates the database schema automatically based on JPA annotations (`spring.jpa.hibernate.ddl-auto=update`). No manual migration scripts are needed during development.

### Data Seeding

On first startup, the `DataInitializer` class automatically creates a default admin user:

| Field      | Value                  |
| ---------- | ---------------------- |
| Username   | `admin`                |
| Password   | `1234` (BCrypt hashed) |
| Role       | `ADMIN`                |

> ⚠️ **Important:** Change the default admin password immediately in production environments.

### Custom Repository Queries

**ProductoRepository:**

| Method                                    | Purpose                                    |
| ----------------------------------------- | ------------------------------------------ |
| `findByActivoTrueAndStockGreaterThan(n)`  | POS: Get active products with stock > n    |
| `findByCodigoBarrasAndActivoTrue(code)`   | POS: Lookup active product by barcode      |

**UserRepository:**

| Method                   | Purpose                          |
| ------------------------ | -------------------------------- |
| `findByUsername(name)`   | Authentication: Find user by username |

---

## Getting Started

### Prerequisites

- **Java** 21 (JDK)
- **Maven** 3.9+ (or use the included `mvnw` wrapper)
- **PostgreSQL** 12+ running on `localhost:5432`
- A database named **`tienda_db`** must exist

### Database Setup

```sql
-- Connect to PostgreSQL and create the database
CREATE DATABASE tienda_db;
```

### Installation

```bash
# Clone the repository
git clone https://github.com/Santiago193/tienda-backend.git

# Navigate to the project directory
cd tienda-backend

# Install dependencies and compile
./mvnw clean install -DskipTests
```

### Running the Server

```bash
# Using Maven wrapper
./mvnw spring-boot:run

# Or using the JAR directly
java -jar target/backend-0.0.1-SNAPSHOT.jar
```

The server will start on `http://localhost:8080`. On first run, you'll see:

```
✅ Usuario ADMIN creado con éxito
```

### Running Tests

```bash
./mvnw test
```

### Quick Verification

After starting the server, test the login endpoint:

```bash
curl -X POST http://localhost:8080/api/login \
  -H "Content-Type: application/json" \
  -d '{"username": "admin", "password": "1234"}'
```

Expected response:
```json
{
  "id": 1,
  "username": "admin",
  "role": "ADMIN",
  "token": "eyJhbGciOiJIUzI1NiJ9..."
}
```

---

## Environment Configuration

### `application.properties`

| Property                             | Default                                 | Description                          |
| ------------------------------------ | --------------------------------------- | ------------------------------------ |
| `spring.application.name`           | `backend`                               | Application name                     |
| `spring.datasource.url`             | `jdbc:postgresql://localhost:5432/tienda_db` | PostgreSQL connection URL       |
| `spring.datasource.username`        | `postgres`                              | Database username                    |
| `spring.datasource.password`        | `1234`                                  | Database password                    |
| `spring.datasource.driver-class-name` | `org.postgresql.Driver`               | JDBC driver                          |
| `spring.jpa.hibernate.ddl-auto`     | `update`                                | Schema auto-update strategy          |
| `spring.jpa.show-sql`               | `true`                                  | Log SQL queries to console           |

> ⚠️ **Security Warning:** The default database password (`1234`) is for development only. Use environment variables or a secrets manager in production.

<!-- TODO: Add application-prod.properties for production profile -->
<!-- TODO: Externalize JWT secret key to application.properties -->
<!-- TODO: Add configurable JWT expiration time -->
<!-- TODO: Add application-dev.properties with H2 for local development without PostgreSQL -->

---

## Features — Roadmap

### API Enhancements

| Feature                              | Status       | Description                                                  |
| ------------------------------------ | ------------ | ------------------------------------------------------------ |
| `POST /api/productos`               | 🔲 Planned   | Create new products from the admin panel                     |
| `DELETE /api/productos/{id}`         | 🔲 Planned   | Soft-delete products (toggle `activo` field)                 |
| Product search & filtering           | 🔲 Planned   | Search by name, category, barcode with pagination            |
| POS endpoints                        | 🔲 Planned   | Sales transactions, cart processing, receipt generation       |
| Reports endpoints                    | 🔲 Planned   | Sales summaries, inventory reports, financial data            |
| Input validation (`@Valid`)          | 🔲 Planned   | Bean Validation annotations on DTOs and request bodies       |
| Global exception handler             | 🔲 Planned   | `@ControllerAdvice` for consistent error responses           |

### Security Improvements

| Feature                              | Status       | Description                                                  |
| ------------------------------------ | ------------ | ------------------------------------------------------------ |
| Externalized JWT secret key          | 🔲 Planned   | Move signing key to `application.properties` / env variable  |
| Token refresh mechanism              | 🔲 Planned   | Refresh tokens to avoid re-authentication on expiry          |
| Password reset functionality         | 🔲 Planned   | Admin-initiated or self-service password reset               |
| Rate limiting on `/api/login`        | 🔲 Planned   | Prevent brute-force attacks on the login endpoint            |
| Last-admin protection                | 🔲 Planned   | Prevent deletion of the last user with ADMIN role            |
| Audit logging                        | 🔲 Planned   | Track login attempts, CRUD operations, and security events   |

### SRI Electronic Invoicing (Ecuador)

| Feature                              | Status       | Description                                                  |
| ------------------------------------ | ------------ | ------------------------------------------------------------ |
| SRI XML generation (Factura v2.1.0)  | 🔲 Planned   | Generate legally compliant electronic invoices               |
| Digital signature (`.p12`)           | 🔲 Planned   | Sign documents with the business's digital certificate       |
| SRI Web Service integration          | 🔲 Planned   | Submit to `RecepcionComprobantesOffline` & `AutorizacionComprobantes` |
| RIDE PDF generation                  | 🔲 Planned   | Printable invoice representation                             |
| Sequential numbering                 | 🔲 Planned   | Auto-numbering per establishment and emission point          |
| Environment toggle (Pruebas/Prod)    | 🔲 Planned   | Switch between SRI testing and production environments       |

### Infrastructure & DevOps

| Feature                              | Status       | Description                                                  |
| ------------------------------------ | ------------ | ------------------------------------------------------------ |
| Docker & Docker Compose              | 🔲 Planned   | Containerized deployment with PostgreSQL                     |
| Spring Profiles (`dev` / `prod`)     | 🔲 Planned   | Environment-specific configuration files                     |
| Flyway / Liquibase migrations        | 🔲 Planned   | Version-controlled database schema migrations                |
| Swagger / OpenAPI documentation      | 🔲 Planned   | Auto-generated interactive API documentation                 |
| CI/CD pipeline                       | 🔲 Planned   | Automated testing and deployment pipeline                    |
| Health & metrics endpoints           | 🔲 Planned   | Spring Boot Actuator for monitoring                          |

---

## Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/my-feature`)
3. Commit your changes (`git commit -m 'feat: add my feature'`)
4. Push to the branch (`git push origin feature/my-feature`)
5. Open a Pull Request

---

## License

This project is private and proprietary.

---

<p align="center">
  <strong>Santiago Castillo</strong> — v0.0.1-SNAPSHOT<br>
  Built with ❤️ using Spring Boot 3.4 & Java 21
</p>
