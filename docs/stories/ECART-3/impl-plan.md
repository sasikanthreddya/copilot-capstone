# Implementation Plan — ECART-3

Three tracks — CartService, ProductService, and frontend — can mostly
proceed in parallel, but CartService's out-of-stock path (T5) needs
ProductService's new endpoint (T8) to exist first. All tracks converge at
T13 (updating the shared overview).

## Tasks

**T1 — CartService: soft-delete/undo migration and entity changes**
Add `status`, `removed_at`, `undo_expires_at` to `cart_item`; drop the
unique `(cart_id, product_id)` constraint; update the `CartItem` entity and
add an `ItemStatus` enum (`ACTIVE`/`REMOVED`).
Files: `cart-service/src/main/resources/db/migration/V2__add_cart_item_undo_columns.sql`
(NEW), `cart-service/src/main/java/.../domain/CartItem.java` (CHANGE),
`cart-service/src/main/java/.../domain/ItemStatus.java` (NEW).
FR/NFR: FR-9, FR-11.
Depends on: none. Size: S.

**T2 — CartService: change-quantity logic (clamp, in-stock path)**
Implement `quantity > 0` handling for `PATCH /api/cart/items/{itemId}`:
look up the `ACTIVE` line; call InventoryService; clamp to
`availableQuantity` and set `message` when the requested quantity exceeds
it; otherwise set the requested quantity; one transaction.
Files: `cart-service/src/main/java/.../service/CartService.java` (CHANGE,
new `changeQuantity` method).
FR/NFR: FR-1, FR-3, FR-4, FR-5, FR-6, FR-8, NFR-2, NFR-3.
Depends on: T1. Size: M.

**T3 — CartService: soft-remove and restore logic**
Implement `quantity == 0` (soft-remove: `status=REMOVED`, `removed_at=now`,
`undo_expires_at=now+1h`) and `POST /api/cart/items/{itemId}/restore`
(restore an `ACTIVE`-eligible `REMOVED` line within its window, clamping to
current `availableQuantity`; `404` if purged/expired; `409` if stock is
now 0). Add the lazy purge of expired `REMOVED` rows on cart read/write.
Files: `cart-service/src/main/java/.../service/CartService.java` (CHANGE),
`cart-service/src/main/java/.../repository/CartRepository.java` (CHANGE if
a new query is needed).
FR/NFR: FR-2, FR-9, FR-11.
Depends on: T1. Size: M.

**T4 — CartService: controller and error mapping**
Wire `PATCH /api/cart/items/{itemId}` and
`POST /api/cart/items/{itemId}/restore`; confirm the existing
optimistic-lock handler maps both to `409 CONCURRENT_UPDATE`
(design-review Finding 1); map restore's zero-stock case to
`409 INSUFFICIENT_STOCK`; keep `400`/`404` reused as-is.
Files: `cart-service/src/main/java/.../controller/CartController.java`
(CHANGE).
FR/NFR: FR-1, FR-2, FR-9, NFR-3.
Depends on: T2, T3. Size: S.

**T5 — CartService: out-of-stock detection and suggestions**
When `availableQuantity` is found to be 0 during a `PATCH`, soft-remove the
line (same as T3), call ProductService's new similar-products endpoint, and
populate `outOfStockItems` (with `suggestedProducts`) and `removedItems` on
the `CartResponse`.
Files: `cart-service/src/main/java/.../service/CartService.java` (CHANGE),
`cart-service/src/main/java/.../client/ProductClient.java` (CHANGE, add
`getSimilarProducts`), `cart-service/src/main/java/.../service/CartMapper.java`
(CHANGE, add `outOfStockItems`/`removedItems` to the response).
FR/NFR: FR-10.
Depends on: T3, T8. Size: M.

**T6 — CartService: tests**
Cover: in-stock change, clamp-with-message, quantity-to-0 soft-remove,
restore within window, restore after expiry (`404`), restore when stock is
still 0 (`409`), out-of-stock detection populating `outOfStockItems`, and
the `409 CONCURRENT_UPDATE` mapping for both endpoints.
Files: `cart-service/src/test/java/.../service/CartServiceChangeQuantityTest.java`
(NEW).
FR/NFR: all of FR-1–FR-11; AC-1 to AC-9.
Depends on: T4, T5. Size: M.

**T7 — ProductService: similar-products query**
Add a repository query returning active products sharing a given
product's `category`, excluding itself, most-available-first is out of
scope (no inventory join in ProductService) — order by name, limited.
Files: `product-service/src/main/java/.../repository/ProductRepository.java`
(CHANGE, add `findSimilar` query).
FR/NFR: FR-10.
Depends on: none. Size: S.

**T8 — ProductService: similar-products endpoint**
Add `GET /api/products/{productId}/similar?limit=4`, returning
`{ "products": [...] }`; `404 PRODUCT_NOT_FOUND` if the product itself
doesn't exist.
Files: `product-service/src/main/java/.../controller/ProductController.java`
(CHANGE), `product-service/src/main/java/.../controller/SimilarProductsResponse.java`
(NEW).
FR/NFR: FR-10.
Depends on: T7. Size: S.

**T9 — Frontend: API client**
Update `changeQuantity(itemId, quantity)` to allow `quantity: 0`; add
`restoreCartItem(itemId)`; extend `CartResponse`/item TypeScript types with
`removedItems` and `outOfStockItems`.
Files: `web/src/api/cartApi.ts` (CHANGE), `web/src/api/types.ts` (CHANGE).
FR/NFR: FR-1, FR-2, FR-9, FR-10.
Depends on: none (built against the fixed contract in `architecture.md`).
Size: S.

**T10 — Frontend: CartContext**
Add a `changeQuantity(itemId, quantity)` action and a `restoreItem(itemId)`
action; expose `removedItems`/`outOfStockItems` from the latest
`CartResponse` for the Cart page to render.
Files: `web/src/context/CartContext.tsx` (CHANGE).
FR/NFR: FR-6, FR-9, FR-10, NFR-2.
Depends on: T9. Size: S.

**T11 — Frontend: Cart page quantity control, undo, out-of-stock**
Wire the stepper/numeric field to `changeQuantity` on every click/keystroke
(FR-5, FR-7, AC-6); track a per-item request sequence and discard a
response that is no longer the latest in-flight request for that item
(design-review Finding 2); render an inline Undo affordance from
`removedItems` (FR-9, AC-7) calling `restoreItem`; render an out-of-stock
indicator and suggested products from `outOfStockItems` (FR-10, AC-8).
Files: `web/src/pages/CartPage.tsx` (NEW).
FR/NFR: FR-1, FR-4, FR-5, FR-6, FR-7, FR-9, FR-10, NFR-1, NFR-4; AC-1, AC-3,
AC-4, AC-6, AC-7, AC-8, AC-9.
Depends on: T10. Size: L.

**T12 — Frontend: tests**
Cover: quantity increase/decrease updates totals immediately, quantity-to-0
removes the line and shows Undo, clamp message at stock limit, rapid
keystrokes don't let a stale response overwrite a newer quantity, restoring
an item, out-of-stock indicator with suggestions.
Files: `web/src/pages/CartPage.test.tsx` (NEW), `web/src/context/CartContext.test.tsx`
(CHANGE, add `changeQuantity`/`restoreItem` cases).
FR/NFR: FR-1, FR-2, FR-4, FR-5, FR-6, FR-7, FR-9, FR-10; AC-1 to AC-9.
Depends on: T11. Size: M.

**T13 — Update `docs/architecture-overview.md`**
Apply ECART-3's approved "Proposed changes to the architecture overview":
update the §4 `PATCH /api/cart/items/{itemId}` row and add the new
`POST .../{itemId}/restore` row; add
`GET /api/products/{productId}/similar` to the supporting-read-APIs table;
update §5 `CART_ITEM` with the new columns and the application-level
uniqueness note; add the `CS -->|similar products| PS` edge to §8.
Files: `docs/architecture-overview.md` (CHANGE).
FR/NFR: documentation only.
Depends on: T6, T12 (document the contract only once both sides implement
and verify it). Size: S.

## Blocked tasks

- **T2** and **T3** blocked until **T1** finishes — both need the
  soft-delete/undo schema and entity changes.
- **T4** blocked until **T2** and **T3** finish — needs both change paths
  to wire into the controller.
- **T5** blocked until **T3** finishes (needs soft-remove) and **T8**
  finishes (needs ProductService's endpoint to call).
- **T6** blocked until **T4** and **T5** finish — needs the finished
  controller and out-of-stock path to test against.
- **T8** blocked until **T7** finishes — needs the repository query.
- **T10** blocked until **T9** finishes — needs the API client methods.
- **T11** blocked until **T10** finishes — needs `CartContext`'s actions
  and derived state.
- **T12** blocked until **T11** finishes — needs the finished Cart page to
  test against.
- **T13** blocked until **T6** and **T12** finish — the overview is only
  updated once the real, tested behavior on both sides matches what's
  being documented as the new baseline.

## Task dependency graph

```mermaid
flowchart LR
    T1 --> T2
    T1 --> T3
    T2 --> T4
    T3 --> T4
    T3 --> T5
    T7 --> T8 --> T5
    T4 --> T6
    T5 --> T6
    T9 --> T10 --> T11 --> T12
    T6 --> T13
    T12 --> T13
```
