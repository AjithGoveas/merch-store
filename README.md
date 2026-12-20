# MerchStore Inventory Management System

A multi-warehouse inventory management backend built with Java 21 and Spring Boot 4. It tracks stock across warehouses, records every movement in an append-only audit ledger, and is safe under concurrent stock mutations.

## Repository Layout

```text
merch-store/
├── backend/                 # Spring Boot application (Maven project)
├── frontend/                # React + TypeScript + Tailwind UI (Vite)
├── docker-compose.yml       # PostgreSQL + backend
├── .github/workflows/       # CI
└── README.md
```

## Key Features

- **Multi-warehouse inventory** with one stock slot per `(product, warehouse)` pair.
- **Append-only `StockMovement` ledger** for `INBOUND`, `OUTBOUND`, and `ADJUSTMENT` operations, including resulting balances.
- **Concurrency safety** using optimistic locking (`@Version`), pessimistic row locks (`PESSIMISTIC_WRITE` / `SELECT ... FOR UPDATE`), and a database unique constraint on `(product_id, warehouse_id)`.
- **Flyway schema migrations** with Hibernate `ddl-auto: validate` so the database schema is owned by versioned SQL.
- **RFC 9457 `ProblemDetail` error responses** for validation, not-found, business-rule, concurrency, and integrity errors.
- **Stable pagination** using Spring Data's `VIA_DTO` serialization (`content` + `page: { size, number, totalElements, totalPages }`).
- **OpenAPI / Swagger UI** at `/swagger-ui/index.html`, with clean `page`, `size`, and `sort` parameter rendering.
- **Actuator health checks** exposing only `health` and `info`.
- **Docker Compose quickstart** with PostgreSQL health-checked before the app starts.

## Tech Stack

| Component | Version / Technology |
|---|---|
| Java | 21 |
| Spring Boot | 4.1.3 (Spring Framework 7) |
| Persistence | Spring Data JPA, Hibernate ORM 7 |
| Database | PostgreSQL 16 |
| Migrations | Flyway 12.4.0 |
| API Docs | SpringDoc OpenAPI 3.2.0 / Swagger UI |
| Observability | Spring Boot Actuator |
| Testing | JUnit 6, Mockito, AssertJ, Testcontainers 2.0.5 |
| Build | Maven Wrapper (`./mvnw`) |
| Containers | Docker multi-stage build + Docker Compose |

## Architecture & Concurrency Strategy

The application is a modular monolith organized by feature packages:

```text
dev.ajithgoveas.merchstore
├── product/       (api, domain, service)
├── warehouse/     (api, domain, service)
├── inventory/     (api, domain, service)
└── shared/        (config, domain, exception)
```

Each feature keeps its own `api` (controllers and DTOs), `domain` (entities and repositories), and `service` layers:

- `api` exposes `/api/v1` REST endpoints and validates request DTOs.
- `service` owns business rules, transactional boundaries, and stock calculations.
- `domain` contains the mapped entities (`Product`, `Warehouse`, `InventoryItem`, `StockMovement`) and Spring Data JPA repositories, including the locked inventory lookup and low-stock filter.
- `shared` holds cross-cutting configuration, auditing base entity, and exception handling.

All modules run in a single Spring Boot process against one PostgreSQL database, so stock updates and ledger inserts share one ACID transaction.

### Stock Mutation Safety

Every stock change goes through `InventoryService.recordMovement(...)` inside a transaction:

1. **Pessimistic row lock:** the existing `InventoryItem` is loaded with `findByProductIdAndWarehouseIdForUpdate(...)` (`@Lock(PESSIMISTIC_WRITE)`), serializing concurrent mutations on the same slot so stock cannot be oversold.
2. **Optimistic version check:** `InventoryItem` also carries `@Version` (`version BIGINT NOT NULL DEFAULT 0`) as a second guard against lost updates. Optimistic lock failures return `409 Concurrent Update Conflict`.
3. **First-time slot race:** if the slot does not exist yet, concurrent requests can race to create it. The unique constraint `uk_inventory_product_warehouse (product_id, warehouse_id)` allows only one insert; losers receive `409 Database Conflict` without corrupting stock or creating duplicates.
4. **Non-negative stock:** the service rejects operations that would make stock negative with `BusinessRuleException` (`400`), and the schema reinforces `CHECK (available_quantity >= 0)` / `CHECK (reorder_threshold >= 0)`.
5. **Audit ledger:** successful mutations write an immutable `StockMovement` row with `quantityDelta` and `balanceAfter`, keeping an append-only history.

Flyway owns the schema via `backend/src/main/resources/db/migration/V1__init_schema.sql`; Hibernate only validates the mapping against it.

## API Overview

Base path: `/api/v1`

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/products` | Create a product |
| `GET` | `/products` | List products (paginated, default sort `id`) |
| `GET` | `/products/{id}` | Get a product by ID |
| `PUT` | `/products/{id}` | Update a product |
| `DELETE` | `/products/{id}` | Delete a product |
| `POST` | `/warehouses` | Create a warehouse |
| `GET` | `/warehouses` | List warehouses (paginated; optional `activeOnly=false`) |
| `GET` | `/warehouses/{id}` | Get a warehouse by ID |
| `PUT` | `/warehouses/{id}` | Update a warehouse |
| `PATCH` | `/warehouses/{id}/deactivate` | Soft-deactivate a warehouse |
| `POST` | `/inventory/movements` | Record `INBOUND`, `OUTBOUND`, or `ADJUSTMENT` |
| `GET` | `/inventory/product/{productId}` | List inventory items for a product |
| `GET` | `/inventory/warehouse/{warehouseId}` | List inventory items for a warehouse |
| `GET` | `/inventory/{inventoryItemId}/movements` | Movement history (paginated, default `createdAt,desc`) |
| `GET` | `/inventory/low-stock` | Items where `availableQuantity <= reorderThreshold` (optional `warehouseId`, paginated) |

**Pagination:** endpoints accepting `Pageable` support `page`, `size`, and `sort` query parameters (for example `?page=0&size=20&sort=id,asc`). Responses use the stable `VIA_DTO` shape with a `page` metadata object. Invalid or unknown sort fields return `400 Invalid Sort or Query Parameter` as `ProblemDetail`.

**Errors:** error responses are RFC 9457 `ProblemDetail` objects, including `400` validation/business/sort errors, `404` missing resources, and `409` integrity/concurrency conflicts.

**Docs & Health:**

- Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- Actuator health: `http://localhost:8080/actuator/health`
- Actuator info: `http://localhost:8080/actuator/info`

## Quickstart (Docker Compose)

```powershell
docker compose up --build -d
docker compose ps
```

The `app` container waits for PostgreSQL to become healthy, runs Flyway migrations on startup, validates the schema with Hibernate, and then serves the API on `http://localhost:8080`. The `frontend` container waits for `app` to become healthy and serves the UI on `http://localhost:3000`, proxying `/api/` to `app:8080` through Nginx.

Useful commands:

```powershell
docker compose logs -f app
Invoke-RestMethod "http://localhost:8080/actuator/health"
docker compose down        # stop containers, keep PostgreSQL data volume
docker compose down -v     # stop containers and wipe the database volume
```

> **Fresh Flyway volume:** if your `pgdata` volume was created by an older Hibernate `ddl-auto: update` setup, start clean once with `docker compose down -v` before `docker compose up --build -d` so Flyway can create its schema history table.

Environment variables such as `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD`, `POSTGRES_PORT`, `APP_PORT`, and `WEB_PORT` can be overridden from the shell or a local `.env`.

No seed migration ships with the application. You can create data through Swagger UI / the REST API, or run SQL directly:

```powershell
docker exec -i merch-store-db psql -U postgres -d merchstore
```

## Frontend (Vite + React + TypeScript)

The operator UI lives in `frontend/` and proxies `/api` requests to the backend. In the Docker Compose stack it is built into a static bundle, served by Nginx at `http://localhost:3000`, and proxies `/api/` to `http://app:8080`.

For local hot-reload development, run only the backend stack and start Vite:

```powershell
# From the repository root, start PostgreSQL + backend
docker compose up -d postgres app

# In another terminal
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173`. Production build check:

```powershell
cd frontend
npm run build
```

The UI covers low-stock monitoring, product and warehouse creation, stock movement recording, and per-item movement history, with RFC 9457 `ProblemDetail` errors surfaced inline.

## Running Tests

```bash
cd backend
./mvnw test
```

On Windows PowerShell, use `cd backend` then `.\mvnw.cmd test`.

The full suite includes unit tests, bean-validation tests, controller slice tests, and Testcontainers PostgreSQL integration tests (`InventoryConcurrencyIT` and `MerchStoreApplicationTests`). **Docker must be running** for the Testcontainers tests.

To run only the non-Docker tests:

```bash
cd backend
./mvnw test -Dtest='!MerchStoreApplicationTests,!InventoryConcurrencyIT'
```

In Windows PowerShell:

```powershell
cd backend
.\mvnw.cmd test "-Dtest=!MerchStoreApplicationTests,!InventoryConcurrencyIT"
```
