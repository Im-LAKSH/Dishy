# Dishy — Full-Stack Food Ordering Application

Dishy is a clean, full-stack food ordering web application built with **Java 25 LTS**, **Spring Boot 4.2**, **Spring Security 7**, **Spring Data JPA**, **MySQL / H2**, and **React 19 + TypeScript 7**.

It uses a conventional layered backend architecture (`Controller → Service → Repository`), session-based authentication with BCrypt password hashing, role- and ownership-based access control, and an editorial React storefront.

---

## Features

- **Real Authentication & Sessions**: Register, sign in, and sign out using Spring Security `HttpOnly`, `SameSite=Lax` session cookies and BCrypt-hashed passwords (write-only in DTOs).
- **Role-Based & Ownership Enforcement**:
  - `CUSTOMER`: Browse kitchens and menus, manage their own cart, place and cancel their own orders.
  - `RESTAURANT_OWNER`: Create kitchens and add/update/delete dishes **only** for kitchens they own.
  - `ADMIN`: Manage users, kitchens, menus, and orders across the platform.
- **Public Kitchen Discovery**: Search kitchens by name, cuisine, description, or address, and filter by cuisine chips.
- **Categorized Menus**: Dishes organized into *Appetizers*, *Mains*, *Beverages*, and *Desserts* with vegetarian/non-vegetarian indicators and a vegetarian-only filter.
- **Single-Restaurant Cart**: Carts are scoped to the authenticated user and prevent mixing items from multiple kitchens (with a confirmation prompt before replacing the bag).
- **Checkout Review & Order History**: Confirm delivery address, phone number, and instructions before placing orders; orders snapshot item prices and support cancellation.
- **Validation & Error Handling**: Jakarta Bean Validation (`@Valid`) and a centralized `@RestControllerAdvice` returning structured JSON errors (`400`, `401`, `403`, `404`, `500`).

---

## Tech Stack

- **Backend**: Java 25 LTS (Eclipse Temurin), Spring Boot 4.2.1, Spring Framework 7.1.1, Spring Security 7.2.1, Spring Data JPA 4.2.1 (Hibernate 7.4.18), Jackson 3.1.9, Tomcat 11.0.30, Jakarta Validation 3.1.1 (Hibernate Validator 9.1.6), Lombok 1.18.48
- **Database**: MySQL 8.x (configured with `mysql-connector-j 26.10.0`; requires env vars) or zero-setup in-memory H2 `2.5.252` (`h2` profile)
- **Frontend**: React 19.3.1, TypeScript 7.1.2, Vite 8.4.4, `@vitejs/plugin-react 6.3.1`, Lucide Icons `1.94.0`
- **Testing**: JUnit Jupiter 6.1.3, Mockito 5.24.0, Spring Boot MockMvc, Spring Security Test (38 tests)

---

## Project Structure

```text
Dishy/
├── pom.xml
├── src/
│   ├── main/java/com/dishy/
│   │   ├── DishyApplication.java
│   │   ├── config/        # SecurityConfig, DishyUserDetails*, DataSeeder, WebConfig
│   │   ├── controller/    # Auth, Health, Restaurant, MenuItem, User, Cart, Order
│   │   ├── dto/           # Request/response DTOs with Bean Validation
│   │   ├── entity/        # User, Restaurant, MenuItem, Cart, CartItem, Order, OrderItem
│   │   ├── exception/     # ErrorResponse, GlobalExceptionHandler, ResourceNotFoundException
│   │   ├── repository/    # Spring Data JPA repositories
│   │   └── service/       # Business logic, ownership checks, transactions
│   └── test/java/com/dishy/ # 38 MockMvc & full-stack integration tests
└── frontend/
    ├── vite.config.ts     # Proxies /api to backend (default http://localhost:8080)
    └── src/
        ├── components/    # Navbar, AuthModal, RestaurantList, RestaurantMenu, CartView, Order*
        ├── services/      # Typed fetch client (api.ts)
        └── types/         # Shared TypeScript interfaces
```

---

## Running Locally

### Option A — Quick Start (In-Memory H2, No MySQL Setup)

1. **Backend** (from project root):
   ```bash
   mvn spring-boot:run -Dspring-boot.run.profiles=h2
   ```
   - API: `http://localhost:8080`
   - Health check: `http://localhost:8080/api/health`
   - H2 Console: `http://localhost:8080/h2-console` (`jdbc:h2:mem:dishydb`, user `sa`, empty password)

2. **Frontend** (in a second terminal):
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
   - Web app: `http://localhost:5173`

*(To point the Vite dev proxy at a different backend port, set `API_PROXY_TARGET=http://localhost:<port>` before running `npm run dev`.)*

### Option B — MySQL

Ensure MySQL 8 is running on `localhost:3306` (`dishy_db` is auto-created if missing). Credentials are **required via environment variables** (no hardcoded fallback passwords in `src/main/resources/application.properties`):

```bash
export SPRING_DATASOURCE_URL="jdbc:mysql://localhost:3306/dishy_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
export SPRING_DATASOURCE_USERNAME="your_user"
export SPRING_DATASOURCE_PASSWORD="your_password"
mvn spring-boot:run
```
*(Add `-Dspring-boot.run.profiles=dev` if you want `DataSeeder` to create demo accounts on an empty database.)*

---

## Seeded Demo Accounts (`h2` / `dev` Profiles Only)

`DataSeeder` is restricted to `@Profile({"h2", "dev"})`. On startup against an empty database, it creates 3 kitchens, 15 menu items, and 4 demo accounts:

| Role | Name | Email | Password |
| :--- | :--- | :--- | :--- |
| `CUSTOMER` | Alex Johnson | `alex@example.com` | `customer123` |
| `RESTAURANT_OWNER` | Chef Marco *(Bella Italia Bistro)* | `marco@bellaitalia.com` | `owner123` |
| `RESTAURANT_OWNER` | Chef Yuki *(Sakura Sushi Bar, Saffron & Ember)* | `yuki@sakurasushi.com` | `owner123` |
| `ADMIN` | System Admin | `admin@dishy.com` | `admin123` |

> **Security notes:** Sessions use `HttpOnly`, `SameSite=Lax` cookies (set `SESSION_COOKIE_SECURE=true` behind HTTPS in production) and CSRF protection (`XSRF-TOKEN` cookie echoed via `X-XSRF-TOKEN` header on mutating API calls). Demo credentials and the H2 console are restricted to local dev profiles (`h2` / `dev`).

---

## REST API Reference

| Area | Method | Endpoint | Access |
| :--- | :--- | :--- | :--- |
| **Health** | `GET` | `/api/health` | Public |
| **Auth** | `POST` | `/api/auth/register` | Public *(creates `CUSTOMER`)* |
| | `POST` | `/api/auth/login` | Public |
| | `POST` | `/api/auth/logout` | Public |
| | `GET` | `/api/auth/me` | Authenticated |
| **Restaurants** | `GET` | `/api/restaurants`, `/api/restaurants/{id}` | Public |
| | `POST` | `/api/restaurants` | `RESTAURANT_OWNER`, `ADMIN` |
| **Menu Items** | `GET` | `/api/restaurants/{restaurantId}/menu-items`, `/api/menu-items/{id}` | Public |
| | `POST` | `/api/restaurants/{restaurantId}/menu-items` | Owner of kitchen, `ADMIN` |
| | `PUT` / `DELETE` | `/api/menu-items/{id}` | Owner of kitchen, `ADMIN` |
| **Cart** | `GET` | `/api/carts/me` | Authenticated |
| | `POST` | `/api/carts/me/items` | Authenticated |
| | `PUT` / `DELETE` | `/api/carts/me/items/{cartItemId}` | Authenticated |
| | `DELETE` | `/api/carts/me` | Authenticated |
| **Orders** | `POST` | `/api/orders` | Authenticated |
| | `GET` | `/api/orders/me` | Authenticated |
| | `GET` | `/api/orders/{id}` | Order owner, `ADMIN` |
| | `PUT` | `/api/orders/{id}/cancel` | Order owner, `ADMIN` |
| **Users** | `GET` / `POST` | `/api/users` | `ADMIN` |
| | `GET` | `/api/users/{id}`, `/api/users/{id}/orders` | Same user, `ADMIN` |

---

## Tests & Build

```bash
# Backend unit, MockMvc security, and H2 integration tests (38 tests)
mvn test

# Frontend TypeScript check & production build
cd frontend
npm run build
```

## Security & Verification Status

- **Backend tests:** `38 / 38` passed (`mvn test` on Java 25 / Spring Boot 4.2.1).
- **Frontend build:** Passed (`tsc && vite build` on React 19 / Vite 8 / TypeScript 7).
- **Dependency scans:** `npm audit` → `0` vulnerabilities; Google OSV Maven scan (`120 / 120` resolved JARs) → `0` findings.
- **Browser QA:** Customer, restaurant owner, and admin workflows verified live with `0` console errors.
- **MySQL live verification:** Not tested in this environment (`MySQL80` service stopped, env vars unset); H2 is verified and retained for local dev and automated tests.

See [MIGRATION_REPORT.md](MIGRATION_REPORT.md) for the full version matrix, breaking changes, and verification notes.
