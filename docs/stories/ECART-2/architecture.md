# Architecture — ECART-2

## Context and goals

This story lets a shopper add a product to the cart from the product page:
quantity 1 if the product is not already in the cart, +1 if it is (FR-1 to
FR-3), with the stock limit enforced by keeping the quantity at the stock
limit and showing a remaining-stock message instead of failing (FR-4, FR-5),
an on-screen confirmation and updated cart badge on success (FR-7), and the
cart persisting across sign-out/browser restart (FR-6). It narrows the
existing `POST /api/cart/items` contract in the overview (clamp-and-succeed
instead of always-409 when the stock limit is reached) and reuses every
other existing component, service, API and data table — no new services, no
new tables, no new tech stack (NFR-1 to NFR-5 are met with the existing
synchronous REST calls, server-side cart storage and transaction/error-format
rules already in the overview).

## Components touched

**Frontend**

- **Product page** (CHANGED) — the existing **Add to Cart** button now
  always adds exactly one unit (no quantity selector, per story assumption);
  is disabled when the product's `availableQuantity` is 0, and also once the
  cart's existing quantity for that product already equals
  `availableQuantity` (AC-3), using the quantity CartContext already holds
  for that product; on a successful call shows the on-screen confirmation
  (FR-7, AC-6); on a clamp response shows the remaining-stock message
  (FR-5).
- **Header cart badge** (CHANGED) — updates from `CartResponse.itemCount`
  returned by the add call, same as it already does for other cart
  operations.
- **CartContext** (CHANGED) — adds an `addItem(productId)` action that calls
  the API and replaces its state with the returned `CartResponse`, consistent
  with how every other cart call already replaces state.
- **api/cartApi.ts** (CHANGED) — adds `addItem(productId)`, a typed wrapper
  over `POST /api/cart/items`; attaches the JWT or guest cart token exactly
  as the other cart calls do, creating a guest cart/token on first use per
  the overview's guest-cart rule.
- **Notifications** (reused without change) — used for both the success
  confirmation and the stock-limit message.

**Backend**

- **CartService** (CHANGED) — `POST /api/cart/items`: looks up the existing
  line for `(cartId, productId)`; computes the target quantity (1 if no
  existing line, else `currentQuantity + 1`); checks `availableQuantity` via
  InventoryService; if the target quantity exceeds `availableQuantity` but
  `availableQuantity > 0`, keeps the line's quantity at `availableQuantity`
  and returns success with a remaining-stock message instead of rejecting
  (FR-4, FR-5); if `availableQuantity` is 0 (nothing can be added), returns
  `409 INSUFFICIENT_STOCK` as before.
- **ProductService**, **InventoryService** — unchanged; still the sources of
  product details and `availableQuantity` respectively.
- **OrderService** — unchanged; not involved in this story.

## APIs added or changed

### `POST /api/cart/items` — CHANGED

Request body: `{ "productId": "uuid" }` (narrowed from the overview's
`{ "productId", "quantity" }` — the product page never lets the shopper
choose a quantity, so the request no longer carries one; the server always
treats the request as "add 1 unit, or clamp").

Success response (`200`): the existing `CartResponse`, with one new optional
field on an item that was clamped:

```json
{
  "cartId": "uuid",
  "items": [
    {
      "itemId": "uuid",
      "productId": "uuid",
      "name": "Toy car",
      "unitPrice": 9.99,
      "quantity": 5,
      "lineTotal": 49.95,
      "availableQuantity": 5,
      "message": "Only 5 left in stock."
    }
  ],
  "itemCount": 5,
  "total": 49.95,
  "currency": "USD",
  "updatedAt": "2026-01-01T12:00:00Z"
}
```

- `message` is present only on the item whose quantity was just clamped to
  `availableQuantity` (FR-5); it is absent on an ordinary add/increment.
- Behavior change from the overview: a request that would exceed stock no
  longer fails outright when some stock remains — it succeeds with the
  quantity clamped and `message` set. `409 INSUFFICIENT_STOCK` is now
  returned only when `availableQuantity` is 0 (nothing can be added) or the
  product does not exist.

Errors: `400 VALIDATION_ERROR` (missing/invalid `productId`),
`404 PRODUCT_NOT_FOUND`, `409 INSUFFICIENT_STOCK` (`availableQuantity` is 0),
`409 CONCURRENT_UPDATE` (reused from the overview's existing optimistic-lock
rule on `cart`/`inventory` — a lost update on this write; the frontend
reloads the cart).

### Reused without change

`GET /api/cart`, `PATCH /api/cart/items/{itemId}`, `DELETE
/api/cart/items/{itemId}`, `GET /api/products/{productId}`, `GET
/api/inventory/{productId}`.

## Data changes

None. `cart_item`'s existing unique `(cart_id, product_id)` constraint is
exactly what makes "already in the cart" an increment rather than a second
line (FR-3), and cart/guest-cart persistence already comes from the
overview's server-side storage and sign-in merge rule (FR-6, NFR-3).

## Sequence diagram

Main flow — add when not in cart, add when already in cart, and the
in-stock clamp:

```mermaid
sequenceDiagram
    participant UI as React SPA (Product page)
    participant CS as CartService
    participant IS as InventoryService

    UI->>CS: POST /api/cart/items { productId }
    CS->>IS: GET /api/inventory/{productId}
    IS-->>CS: availableQuantity

    alt product not already in cart
        CS->>CS: target quantity = 1
    else product already in cart at quantity Q
        CS->>CS: target quantity = Q + 1
    end

    alt target quantity <= availableQuantity
        CS->>CS: set line to target quantity
        CS-->>UI: 200 CartResponse
        UI->>UI: show confirmation, update cart badge
    else 0 < availableQuantity < target quantity
        CS->>CS: clamp line to availableQuantity
        CS-->>UI: 200 CartResponse (item.message = remaining stock text)
        UI->>UI: show stock-limit message, update cart badge
    end
```

Error flow — nothing left to add:

```mermaid
sequenceDiagram
    participant UI as React SPA (Product page)
    participant CS as CartService
    participant IS as InventoryService

    UI->>CS: POST /api/cart/items { productId }
    CS->>IS: GET /api/inventory/{productId}
    IS-->>CS: availableQuantity = 0
    CS-->>UI: 409 INSUFFICIENT_STOCK { details.availableQuantity: 0 }
    UI->>UI: keep Add to Cart disabled, show out-of-stock state
```

## FR/NFR coverage

| Requirement | Met by |
| --- | --- |
| FR-1 | Product page Add to Cart button (disabled when out of stock) + `POST /api/cart/items` |
| FR-2 | `POST /api/cart/items` — no existing line → target quantity 1 |
| FR-3 | `POST /api/cart/items` — existing line → target quantity `Q + 1`, same `itemId` (unique `cart_id, product_id`) |
| FR-4 | `POST /api/cart/items` clamp against InventoryService `availableQuantity` |
| FR-5 | `POST /api/cart/items` clamp + item `message`; Product page stock-limit message |
| FR-6 | Existing server-side cart storage + guest-cart sign-in merge rule (overview §6) |
| FR-7 | `CartResponse.itemCount` on every response; Product page confirmation + Header cart badge |
| NFR-1 | Synchronous REST round trip; confirmation shown directly from the response |
| NFR-2 | InventoryService remains the single source of `availableQuantity`, read on every add |
| NFR-3 | Server-side cart storage, unaffected by sign-out/browser close (overview §6) |
| NFR-4 | Product page Add to Cart control, confirmation and message reuse the existing responsive layout |
| NFR-5 | Each add is one CartService transaction; a failed call leaves the cart's existing lines untouched |

## Proposed changes to the architecture overview

- Section 4 (Existing cart REST APIs): update the `POST /api/cart/items`
  row — request body is `{ "productId": "uuid" }` only (drop `quantity`);
  success response's item gains an optional `message` field; narrow the
  errors column so `409 INSUFFICIENT_STOCK` applies only when
  `availableQuantity` is 0.
- Section 2 (Frontend): note that the product page's Add to Cart button is
  disabled when the product is out of stock, and also once the cart's
  quantity for that product already equals its available stock.
