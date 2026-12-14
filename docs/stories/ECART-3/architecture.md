# Architecture — ECART-3

## Context and goals

This story changes the Cart page so a shopper can change an item's quantity
(stepper or numeric field) and see totals update immediately, with the
stock limit enforced live (FR-1 to FR-8), quantity-to-0 treated as an
auto-remove with a 1-hour undo window (FR-9, FR-11), and a concurrent
stock depletion surfaced as an out-of-stock indicator with same-category
suggestions (FR-10). It changes the existing `PATCH /api/cart/items/{itemId}`
contract (clamp instead of reject, and accept quantity 0 as remove), adds one
new CartService API (restore), adds one new ProductService read API
(similar products), and adds soft-delete/undo columns to `cart_item`. No new
services and no new tech stack are introduced (NFR-1 to NFR-4 are met by
existing synchronous REST calls and optimistic locking already in the
overview).

## Components touched

**Frontend**

- **Cart page** (CHANGED) — the existing quantity control (stepper + numeric
  field) now validates against `availableQuantity` on every keystroke/click
  (FR-5 to FR-7), shows the clamp message returned by the API (FR-4), shows
  a per-line "Undo" affordance when a line is auto-removed (FR-9), and shows
  an out-of-stock indicator with suggested products for a line that goes out
  of stock mid-update (FR-10). Because FR-7 fires a `PATCH` per keystroke,
  the control tracks a per-item request sequence and discards any response
  that is no longer the latest in-flight request for that item, so a stale
  response from an earlier keystroke can never overwrite a newer one.
- **CartContext** (CHANGED) — still replaces its state with the full
  `CartResponse` on every call; now also reads the optional `removedItems`
  and `outOfStockItems` fields (see below) from that response to drive the
  undo affordance and the out-of-stock indicator.
- **api/cartApi.ts** (CHANGED) — `changeQuantity(itemId, quantity)` now
  allows `quantity: 0`; adds `restoreCartItem(itemId)` wrapping the new
  restore API.
- **Notifications** (CHANGED) — reused for the stock-limit clamp message
  (FR-4); the undo affordance itself is rendered inline on the cart line
  (driven by `removedItems`, which the backend keeps for 1 hour), not as a
  transient toast, so it survives a page reload within the undo window.

**Backend**

- **CartService** (CHANGED) — `PATCH /api/cart/items/{itemId}`: accepts
  `quantity >= 0`; clamps to `availableQuantity` and succeeds instead of
  returning `409 INSUFFICIENT_STOCK` when `availableQuantity > 0`; soft-removes
  the line (instead of hard-deleting) when quantity is 0 or when
  `availableQuantity` is 0, keeping it restorable for 1 hour; calls
  ProductService for same-category suggestions when a line goes out of
  stock. Adds a lazy expiry check (on every cart read/write) that purges
  soft-removed lines whose undo window has passed.
- **CartService** (NEW API) — `POST /api/cart/items/{itemId}/restore`
  restores a soft-removed line within its 1-hour window (FR-9, FR-11).
- **ProductService** (NEW API) — `GET /api/products/{productId}/similar`
  returns active, in-stock products in the same category, excluding the
  product itself, for the out-of-stock suggestion (FR-10).
- **InventoryService** — unchanged; still the sole source of
  `availableQuantity`.
- **OrderService** — unchanged; not involved in this story.

## APIs added or changed

### `PATCH /api/cart/items/{itemId}` — CHANGED

Request body: `{ "quantity": 0 }` (now allows 0; previously required `>= 1`).

Behavior change from the overview: on `quantity > availableQuantity` the
call now clamps and succeeds (`200`) instead of returning
`409 INSUFFICIENT_STOCK`; `quantity: 0` now soft-removes the line (`200`)
instead of being rejected.

Success response (`200`): the existing `CartResponse`, extended with two
optional fields (additive — existing consumers that ignore unknown fields
are unaffected):

```json
{
  "cartId": "uuid",
  "items": [ /* unchanged item shape, only ACTIVE lines */ ],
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

- `removedItems` is present only for a line the request just auto-removed
  (quantity set to 0), and only while its undo window is open (FR-9).
- `outOfStockItems` is present only for a line whose `availableQuantity`
  was found to be 0 during this update (FR-10); the line is soft-removed
  the same way as a quantity-to-0 removal, so it also appears in
  `removedItems` with the same `undoExpiresAt`.
- When the requested quantity is clamped (because
  `0 < availableQuantity < requestedQuantity`), the clamped item appears in
  `items` at `availableQuantity`, and `message` (new field on the item,
  e.g. `"Only 3 left in stock."`) carries the remaining-stock text (FR-4).

Errors: `400 VALIDATION_ERROR`, `404 CART_ITEM_NOT_FOUND`,
`409 CONCURRENT_UPDATE` (reused, overview §6). (`409 INSUFFICIENT_STOCK` is
no longer returned by this endpoint — see clamp behavior above.)

### `POST /api/cart/items/{itemId}/restore` — NEW

Restores a soft-removed line within its 1-hour undo window (FR-9, FR-11).

Request body: none.

Success response: `200 CartResponse`, with the restored line back in
`items` at its prior quantity (clamped to current `availableQuantity` if
stock has since dropped below that quantity).

Errors: `404 CART_ITEM_NOT_FOUND` (never removed, already purged, or undo
window expired), `409 INSUFFICIENT_STOCK` (stock is now 0, so nothing can be
restored), `409 CONCURRENT_UPDATE` (reused, overview §6).

### `DELETE /api/cart/items/{itemId}` — unchanged (listed by name only)

### `GET /api/products/{productId}/similar` — NEW (ProductService)

`GET /api/products/{productId}/similar?limit=4`

Response (`200`):

```json
{
  "products": [
    { "productId": "uuid", "name": "Toy bike", "unitPrice": 12.5 }
  ]
}
```

Returns active products sharing the given product's `category`, excluding
itself, most-available first, up to `limit` (default 4). Used by CartService
to populate `outOfStockItems[].suggestedProducts` (FR-10).

Errors: `404 PRODUCT_NOT_FOUND`.

### Reused without change

`GET /api/cart`, `POST /api/cart/items`, `GET /api/products/{productId}`,
`GET /api/inventory/{productId}`.

## Data changes

`cart_item` (CartService) — add columns to support soft-remove/undo:

| Column | Type | Notes |
| --- | --- | --- |
| `status` | `VARCHAR(16)` not null, default `'ACTIVE'` | `ACTIVE` or `REMOVED` |
| `removed_at` | `DATETIME(6)` nullable | set when soft-removed |
| `undo_expires_at` | `DATETIME(6)` nullable | `removed_at + 1 hour`; past this, the row is purged |

Migration: `V<n>__add_cart_item_undo_columns.sql` adds the three columns.
The existing unique constraint on `(cart_id, product_id)` is dropped and
replaced by an application-level check (CartService only enforces
uniqueness among `ACTIVE` rows), because a soft-removed row may coexist
with a new `ACTIVE` row for the same product while its undo window is
open.

Expired `REMOVED` rows (`undo_expires_at` in the past) are purged lazily by
CartService on the next read or write for that cart; no new scheduled job
is introduced.

## Sequence diagram

Main flow — quantity change, including the in-stock clamp and the
quantity-to-0 auto-remove:

```mermaid
sequenceDiagram
    participant UI as React SPA (Cart page)
    participant CS as CartService
    participant IS as InventoryService

    UI->>CS: PATCH /api/cart/items/{itemId} { quantity }
    CS->>IS: GET /api/inventory/{productId}
    IS-->>CS: availableQuantity

    alt quantity == 0
        CS->>CS: soft-remove line (status=REMOVED, undo_expires_at=+1h)
        CS-->>UI: 200 CartResponse (removedItems: [line])
        UI->>UI: show inline Undo affordance for the line
    else quantity > availableQuantity > 0
        CS->>CS: clamp quantity to availableQuantity
        CS-->>UI: 200 CartResponse (item.message = remaining stock text)
        UI->>UI: show stock-limit message, update line/cart totals
    else quantity within stock
        CS->>CS: update line quantity
        CS-->>UI: 200 CartResponse
        UI->>UI: update line total and cart total immediately
    end
```

Error/edge flow — stock depleted to 0 during the update, plus undo:

```mermaid
sequenceDiagram
    participant UI as React SPA (Cart page)
    participant CS as CartService
    participant IS as InventoryService
    participant PS as ProductService

    UI->>CS: PATCH /api/cart/items/{itemId} { quantity }
    CS->>IS: GET /api/inventory/{productId}
    IS-->>CS: availableQuantity = 0
    CS->>CS: soft-remove line (status=REMOVED, undo_expires_at=+1h)
    CS->>PS: GET /api/products/{productId}/similar
    PS-->>CS: suggested products (same category)
    CS-->>UI: 200 CartResponse (outOfStockItems: [line + suggestions])
    UI->>UI: show out-of-stock indicator + suggested products

    opt shopper clicks Undo within 1 hour
        UI->>CS: POST /api/cart/items/{itemId}/restore
        CS->>IS: GET /api/inventory/{productId}
        IS-->>CS: availableQuantity
        alt availableQuantity > 0
            CS->>CS: restore line (clamped to availableQuantity if needed)
            CS-->>UI: 200 CartResponse (line restored)
        else availableQuantity == 0
            CS-->>UI: 409 INSUFFICIENT_STOCK
            UI->>UI: keep out-of-stock indicator
        end
    end
```

## FR/NFR coverage

| Requirement | Met by |
| --- | --- |
| FR-1 | Cart page stepper/numeric field (unchanged control) + `PATCH /api/cart/items/{itemId}` |
| FR-2 | `PATCH .../{itemId}` with `quantity: 0` → soft-remove |
| FR-3 | `PATCH .../{itemId}` clamp logic against InventoryService `availableQuantity` |
| FR-4 | `PATCH .../{itemId}` clamp + item `message`; Cart page stock-limit message |
| FR-5 | Cart page applies change on stepper click / keystroke, no confirm step; `PATCH .../{itemId}` |
| FR-6 | `CartResponse.items[].lineTotal` and `.total` returned on every `PATCH`; CartContext replaces state immediately |
| FR-7 | Cart page validates numeric input on every keystroke against `availableQuantity` already held in CartContext, calling `PATCH .../{itemId}` per change |
| FR-8 | `PATCH .../{itemId}` clamp bound is `availableQuantity` only; no other cap |
| FR-9 | `PATCH .../{itemId}` soft-remove + `removedItems`; `POST .../{itemId}/restore`; Cart page inline Undo affordance |
| FR-10 | `PATCH .../{itemId}` `outOfStockItems` + `GET /api/products/{productId}/similar`; Cart page out-of-stock indicator and suggestions |
| FR-11 | `cart_item.undo_expires_at` (1 hour); `POST .../{itemId}/restore` returns `404` past that time; lazy purge |
| NFR-1 | Synchronous REST round trip per change; CartContext replaces state on every response (no polling) |
| NFR-2 | InventoryService remains the single source of `availableQuantity`, read on every `PATCH`/`restore` |
| NFR-3 | Each `PATCH`/`restore` is one CartService transaction; a failed call leaves prior cart state untouched (existing error-format/transaction rule) |
| NFR-4 | Cart page quantity control, totals, messages and out-of-stock indicator reuse the existing responsive Cart page layout |

## Proposed changes to the architecture overview

- Section 4 (Existing cart REST APIs): update `PATCH /api/cart/items/{itemId}`
  row — request body allows `quantity: 0`; success response gains optional
  `removedItems`/`outOfStockItems` fields and per-item `message`; remove
  `409 INSUFFICIENT_STOCK` from its errors column.
- Section 4: add the new `POST /api/cart/items/{itemId}/restore` row.
- Section 4: add `GET /api/products/{productId}/similar` to the "Supporting
  read APIs" table.
- Section 5 (Data model): add `status`, `removed_at`, `undo_expires_at` to
  `CART_ITEM`; remove the unique `(cart_id, product_id)` constraint note (now
  enforced in application code, scoped to `ACTIVE` rows only).
- Section 8 (Component diagram): add the `CS -->|similar products| PS` edge
  for the new ProductService call.
