# ECART Architecture Overview

> **Stack is set:** React frontend, Spring Boot (Java 17) REST services and
> MySQL 8 (Spring Data JPA, MySQL Connector/J, Flyway). Stories must use this
> stack and must not propose a different one. Every story's `architecture.md` (Step 2) is written as a change against this
> file, so keep it accurate.

This is the single, shared description of the ECART e-commerce cart app. It is
the baseline that every story builds on. Per-story files in
`docs/stories/<JIRA-KEY>/architecture.md` describe only what a story changes;
they must not redefine the architecture. Proposed changes to this file are
listed separately in each story's `architecture.md` and applied here only after
they are approved.

## 1. Tech stack

| Layer | Technology | Notes |
| --- | --- | --- |
| Frontend | React 18 (TypeScript), React Router, fetch-based API client | Single-page app, responsive for desktop and mobile |
| Backend | Java 17, Spring Boot 3 (Spring Web, Spring Data JPA, Bean Validation) | One Spring Boot service per domain, REST + JSON |
| Database | MySQL 8 (InnoDB, utf8mb4) with MySQL Connector/J (`com.mysql:mysql-connector-j`) | Accessed through Spring Data JPA; schema managed by Flyway (`flyway-core` + `flyway-mysql`); each service owns its own tables. See section 7 |
| API gateway | Spring Cloud Gateway | Single entry point `/api/**`, routes to services, validates auth |
| Auth | OAuth 2.0 / OIDC, JWT bearer tokens | Validated at gateway and in each service (Spring Security resource server) |
| Build / test | Maven, JUnit 5, Mockito, Testcontainers (MySQL 8 image); Vitest + React Testing Library | |
| Observability | SLF4J + Logback (JSON), Micrometer, correlation ID header | |

## 2. Frontend

React SPA (`web/`) talking only to the API gateway.

| Area | Responsibility |
| --- | --- |
| Product page | Shows product details and stock state; **Add to Cart** button, disabled when the product is out of stock or when the cart already holds it at the stock limit |
| Cart page | Lists cart lines with a stepper + numeric quantity control (validated against stock on every click/keystroke, with a per-item request sequence so a stale response can't overwrite a newer one), line totals, cart total, an inline Undo affordance for a just-removed line (1-hour window), an out-of-stock indicator with same-category suggested products, empty-cart state |
| Header cart badge | Shows the cart item count (total quantity) |
| Cart state (`CartContext`) | Holds the current cart returned by the API; every cart call returns the full cart, which replaces local state |
| API client (`api/cartApi.ts`, `api/productApi.ts`) | Typed wrappers over the REST APIs below; attaches the JWT or guest cart token; maps the standard error format to UI messages |
| Notifications | Toast/banner component for confirmations and error messages |

## 3. Backend services

| Service | Responsibility | Owns data |
| --- | --- | --- |
| **ProductService** | Product catalogue: product details, price, category | `product` |
| **InventoryService** | Stock levels per product; answers "how many units are available" | `inventory` |
| **CartService** | Shopper and guest carts: add, change quantity, remove, get cart; computes line and cart totals; checks stock with InventoryService | `cart`, `cart_item` |
| **OrderService** | Turns a cart into an order at checkout; reserves/decrements stock through InventoryService | `orders`, `order_item` |

Service-to-service calls are synchronous REST over the internal network.
CartService calls ProductService (price, name) and InventoryService (available
quantity). Only InventoryService writes stock.

## 4. Existing cart REST APIs (CartService)

Base path through the gateway: `/api/cart`. All requests and responses are JSON.
The caller is identified by the JWT (signed-in shopper) or by the
`X-Guest-Cart-Token` header (guest). Every successful call returns the full
`CartResponse`.

| Operation | Method and path | Request body | Success response | Errors |
| --- | --- | --- | --- | --- |
| Get cart | `GET /api/cart` | none | `200 CartResponse` (empty cart if none exists) | `401 UNAUTHORIZED` |
| Add item | `POST /api/cart/items` | `{ "productId": "uuid" }` | `200 CartResponse` (adds quantity 1, or increases the existing line by 1; clamped to stock instead of rejected when some stock remains) | `400 VALIDATION_ERROR`, `404 PRODUCT_NOT_FOUND`, `409 INSUFFICIENT_STOCK` (only when stock is 0), `409 CONCURRENT_UPDATE` |
| Change quantity | `PATCH /api/cart/items/{itemId}` | `{ "quantity": 0 }` (0 or more; 0 soft-removes the line) | `200 CartResponse` (clamped to stock instead of rejected when some stock remains; a line found out of stock is soft-removed) | `400 VALIDATION_ERROR`, `404 CART_ITEM_NOT_FOUND`, `409 CONCURRENT_UPDATE` |
| Restore item | `POST /api/cart/items/{itemId}/restore` | none | `200 CartResponse` (restores a soft-removed line within its 1-hour undo window, clamped to current stock if it has dropped) | `404 CART_ITEM_NOT_FOUND` (never removed, already purged, or window expired), `409 INSUFFICIENT_STOCK` (stock is now 0), `409 CONCURRENT_UPDATE` |
| Remove item | `DELETE /api/cart/items/{itemId}` | none | `200 CartResponse` | `404 CART_ITEM_NOT_FOUND` |

`CartResponse`:

```json
{
  "cartId": "uuid",
  "items": [
    {
      "itemId": "uuid",
      "productId": "uuid",
      "name": "Toy car",
      "unitPrice": 9.99,
      "quantity": 2,
      "lineTotal": 19.98,
      "availableQuantity": 5,
      "message": "Only 2 left in stock."
    }
  ],
  "itemCount": 2,
  "total": 19.98,
  "currency": "USD",
  "updatedAt": "2026-01-01T12:00:00Z",
  "removedItems": [
    {
      "itemId": "uuid",
      "productId": "uuid",
      "name": "Toy car",
      "quantity": 2,
      "undoExpiresAt": "2026-01-01T13:00:00Z"
    }
  ],
  "outOfStockItems": [
    {
      "itemId": "uuid",
      "productId": "uuid",
      "name": "Toy car",
      "availableQuantity": 0,
      "message": "This item just went out of stock.",
      "suggestedProducts": [
        { "productId": "uuid", "name": "Toy bike", "unitPrice": 12.5 }
      ]
    }
  ]
}
```

`items[].message` is present only on a line just clamped to `availableQuantity`.
`removedItems` and `outOfStockItems` are present only when this request
soft-removed or found a line out of stock; both are empty arrays otherwise.
`409 INSUFFICIENT_STOCK` carries `details.availableQuantity` so the UI can show
the remaining stock count.

Supporting read APIs used by the frontend:

| Service | Method and path | Response |
| --- | --- | --- |
| ProductService | `GET /api/products/{productId}` | Product details |
| ProductService | `GET /api/products/{productId}/similar?limit=4` | `{ "products": [{ "productId", "name", "unitPrice" }] }` — active products in the same category, excluding itself |
| InventoryService | `GET /api/inventory/{productId}` | `{ "productId", "availableQuantity" }` |

## 5. Data model

```mermaid
erDiagram
    PRODUCT ||--|| INVENTORY : "has stock"
    CART ||--o{ CART_ITEM : contains
    PRODUCT ||--o{ CART_ITEM : "referenced by"

    PRODUCT {
        uuid id PK
        string sku
        string name
        string category
        decimal price
        string currency
        boolean active
    }
    INVENTORY {
        uuid product_id PK
        int available_quantity
        bigint version "optimistic lock"
        timestamp updated_at
    }
    CART {
        uuid id PK
        string owner_type "SHOPPER or GUEST"
        string shopper_id "null for guests"
        uuid guest_token "null for shoppers"
        timestamp created_at
        timestamp updated_at
        bigint version "optimistic lock"
    }
    CART_ITEM {
        uuid id PK
        uuid cart_id FK
        uuid product_id
        int quantity "greater than 0 while ACTIVE"
        decimal unit_price "price snapshot"
        timestamp added_at
        string status "ACTIVE or REMOVED"
        timestamp removed_at "set when soft-removed"
        timestamp undo_expires_at "removed_at + 1 hour; purged lazily past this"
    }
```

Rules:
- One `ACTIVE` `CART_ITEM` per product per cart, enforced in application code
  (CartService), not a schema constraint — a `REMOVED` line for the same
  product may coexist while its 1-hour undo window is open.
- `quantity` is always at least 1 while `ACTIVE`; a line reduced to quantity
  0, or found out of stock, is soft-removed (`status = REMOVED`) rather than
  deleted, and is purged lazily once `undo_expires_at` has passed.
- Carts are stored server-side, so they survive sign-out and browser restarts.
- Totals are computed by CartService on every read; they are not stored.
- In MySQL, `uuid` columns are stored as `CHAR(36)`, `decimal` as
  `DECIMAL(12,2)` and `timestamp` as `DATETIME(6)` in UTC.

## 6. Cross-cutting concerns

**Authentication.** The gateway validates the JWT and forwards the shopper ID.
Services also validate the token (defence in depth). Cart endpoints accept
either a JWT or a guest cart token.

**Guest carts.** A first cart call without a JWT creates a guest cart and
returns its token, which the frontend stores in `localStorage` and sends as
`X-Guest-Cart-Token`. On sign-in the guest cart is merged into the shopper's
cart (quantities added, capped at available stock) and the guest cart is
deleted.

**Error format.** All services return errors as:

```json
{
  "code": "INSUFFICIENT_STOCK",
  "message": "Only 3 left in stock.",
  "details": { "availableQuantity": 3 },
  "correlationId": "c0ffee-1234"
}
```

HTTP status follows the error: 400 validation, 401/403 auth, 404 not found,
409 conflict (stock, concurrent update), 5xx server errors. A failed write never
changes the cart (each cart write is one database transaction).

**Concurrency.** `cart` and `inventory` use optimistic locking (`version`).
A lost update returns `409 CONCURRENT_UPDATE`; the frontend reloads the cart.

**Logging and tracing.** Structured JSON logs with `correlationId` (from the
`X-Correlation-Id` header, generated at the gateway if missing), shopper or
guest ID hashed, no tokens or personal data in logs. Micrometer metrics per
endpoint (latency, error rate).

**Validation.** Bean Validation on request DTOs; quantities must be integers
greater than or equal to 0 (0 is only meaningful where a story allows it).

## 7. Database connection

Based on the developer's existing local MySQL config. All services connect to
one MySQL 8 database; each service owns and migrates only its own tables.
Secrets are never written into files: they come from environment variables.

`src/main/resources/application.properties` (each service):

```properties
spring.datasource.url=jdbc:mysql://${DB_HOST:localhost}:${DB_PORT:3306}/${DB_NAME:toolshop_clone}?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
spring.datasource.username=${DB_USERNAME:root}
spring.datasource.password=${DB_PASSWORD}
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

spring.jpa.hibernate.ddl-auto=validate
spring.jpa.open-in-view=false
spring.flyway.enabled=true
spring.flyway.locations=classpath:db/migration
```

| Setting | Value |
| --- | --- |
| Host | `localhost` (override with `DB_HOST`) |
| Port | `3306` (override with `DB_PORT`) |
| Database | `toolshop_clone` (override with `DB_NAME`, for example a dedicated `ecart` database) |
| Username | `root` (override with `DB_USERNAME`) |
| Password | `DB_PASSWORD` environment variable only; never stored in the repo |

Notes:
- Schema changes go through Flyway migrations (`db/migration/V<n>__<desc>.sql`);
  `ddl-auto=validate` makes Hibernate check the schema instead of changing it.
- `useSSL=false` and `allowPublicKeyRetrieval=true` suit a local practice
  database only; use SSL for any shared or hosted database.

## 8. Component diagram

```mermaid
flowchart LR
    subgraph Browser
        UI["React SPA<br/>Product page, Cart page,<br/>Cart badge, CartContext"]
    end

    UI -->|"HTTPS /api/** (JWT or guest token)"| GW["API Gateway<br/>(Spring Cloud Gateway)"]
    IDP["Identity provider<br/>(OAuth 2.0 / OIDC)"] -.->|issues JWT| UI
    GW -.->|validates JWT| IDP

    GW --> CS["CartService"]
    GW --> PS["ProductService"]
    GW --> IS["InventoryService"]
    GW --> OS["OrderService"]

    CS -->|price, name| PS
    CS -->|similar products| PS
    CS -->|available quantity| IS
    OS -->|reads cart| CS
    OS -->|reserve stock| IS

    CS --> CDB[("MySQL 8<br/>cart, cart_item")]
    PS --> PDB[("MySQL 8<br/>product")]
    IS --> IDB[("MySQL 8<br/>inventory")]
    OS --> ODB[("MySQL 8<br/>orders, order_item")]
```

## 9. How stories use this file

- Step 2 (`/architecture`) reads this file first and writes only the story's
  change: components touched, APIs added or changed, data changes, a sequence
  diagram and FR/NFR coverage.
- Steps 3 and 4 (`/design-review`, `/impl-plan`) check the story's design and
  plan for consistency with this file.
- Any change a story needs here is listed under "Proposed changes to the
  architecture overview" in that story's `architecture.md`, and is applied to
  this file only after approval.
