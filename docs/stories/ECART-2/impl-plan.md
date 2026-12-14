# Implementation Plan — ECART-2

> **Assumption:** no application code exists in the repo yet (only `docs/`
> and `.github/`). File paths below follow the overview's own naming
> (`web/` for the React SPA, one Spring Boot module per domain service:
> `cart-service/`, `product-service/`, `inventory-service/`) as a
> conventional layout, since there is no existing structure to match.

Two independent tracks — backend (CartService) and frontend — can proceed
in parallel against the contract already fixed in `architecture.md`; they
converge only at T10 (updating the shared overview).

## Tasks

**T1 — CartService: add-item request/response DTOs**
Add `AddCartItemRequest` (`productId` only, no `quantity`) and extend the
cart-item response DTO with an optional `message` field, matching the
`POST /api/cart/items` contract in `architecture.md`.
Files: `cart-service/src/main/java/.../dto/AddCartItemRequest.java` (NEW),
`cart-service/src/main/java/.../dto/CartItemResponse.java` (CHANGE).
FR/NFR: FR-4, FR-5.
Depends on: none. Size: S.

**T2 — CartService: add-to-cart logic**
Implement the add flow: look up the existing line for `(cartId,
productId)`; compute target quantity (`1` if none, else `currentQuantity +
1`); call InventoryService for `availableQuantity`; if target quantity
exceeds it but `availableQuantity > 0`, clamp the line to
`availableQuantity` and set `message`; otherwise set the line to the target
quantity; persist in one transaction.
Files: `cart-service/src/main/java/.../service/CartService.java` (CHANGE).
FR/NFR: FR-1, FR-2, FR-3, FR-4, FR-5, NFR-2, NFR-5.
Depends on: T1. Size: M.

**T3 — CartService: controller and error mapping**
Wire `POST /api/cart/items` to the new DTOs and service method; return
`409 INSUFFICIENT_STOCK` only when `availableQuantity` is 0; confirm the
existing optimistic-lock exception handler maps a lost update on this write
to `409 CONCURRENT_UPDATE` (reused, not new); keep `400`/`404` validation
reused as-is.
Files: `cart-service/src/main/java/.../controller/CartController.java`
(CHANGE), `cart-service/src/main/java/.../exception/GlobalExceptionHandler.java`
(CHANGE if the optimistic-lock mapping doesn't already cover this write
path).
FR/NFR: FR-4, FR-5, NFR-5.
Depends on: T2. Size: S.

**T4 — CartService: tests**
Cover: not-in-cart add, already-in-cart increment, clamp-with-message,
zero-stock reject, concurrent-update conflict, and the transaction-safety
rule (a failed add leaves existing lines untouched).
Files: `cart-service/src/test/java/.../CartServiceAddItemTest.java` (NEW),
`cart-service/src/test/java/.../CartControllerAddItemIT.java` (NEW,
Testcontainers MySQL per overview §1).
FR/NFR: all of FR-1–FR-7, NFR-2, NFR-5; AC-1 to AC-6.
Depends on: T3. Size: M.

**T5 — Frontend: API client**
Add `addItem(productId)` to `cartApi.ts`, narrowed to the `{ productId }`
request; attach JWT or guest cart token exactly as existing cart calls do,
creating a guest token on first use; update the shared `CartResponse`/item
TypeScript types to include the optional `message` field.
Files: `web/src/api/cartApi.ts` (CHANGE), `web/src/api/types.ts` (CHANGE).
FR/NFR: FR-1, FR-2, FR-3, NFR-1.
Depends on: none (built against the fixed contract in `architecture.md`).
Size: S.

**T6 — Frontend: CartContext**
Add an `addItem(productId)` action that calls the API client and replaces
context state with the returned `CartResponse`; expose a helper to read the
current cart quantity for a given `productId` (needed by T7's disable
logic).
Files: `web/src/context/CartContext.tsx` (CHANGE).
FR/NFR: FR-2, FR-3, FR-7, NFR-1, NFR-2.
Depends on: T5. Size: S.

**T7 — Frontend: Product page**
Wire **Add to Cart** to `CartContext.addItem`; disable the button when
`availableQuantity === 0` or when the cart's existing quantity for the
product already equals `availableQuantity` (design-review Finding 1, AC-3);
show the on-screen confirmation on success (FR-7, AC-6); show the
remaining-stock message via Notifications when the response item carries
`message` (FR-5, AC-4).
Files: `web/src/pages/ProductPage.tsx` (CHANGE).
FR/NFR: FR-1, FR-4, FR-5, FR-7, NFR-4; AC-1, AC-3, AC-4, AC-6.
Depends on: T6. Size: M.

**T8 — Frontend: Header cart badge**
Verify the existing badge re-renders from `CartContext`'s `itemCount` after
`addItem`; adjust only if the badge reads cart state through a path that
`addItem` doesn't update.
Files: `web/src/components/HeaderCartBadge.tsx` (verify; CHANGE only if
needed).
FR/NFR: FR-7.
Depends on: T6. Size: S.

**T9 — Frontend: tests**
Cover: add when not in cart, add when already in cart, clamp message and
disabled-at-limit state, out-of-stock disabled state, confirmation display,
cart badge update.
Files: `web/src/pages/ProductPage.test.tsx` (NEW), `web/src/context/CartContext.test.tsx`
(NEW), `web/src/api/cartApi.test.ts` (NEW) — Vitest + React Testing Library
per overview §1.
FR/NFR: FR-1, FR-4, FR-5, FR-7, NFR-4; AC-1, AC-3, AC-4, AC-6.
Depends on: T7, T8. Size: M.

**T10 — Update `docs/architecture-overview.md`**
Apply the two approved items under ECART-2's "Proposed changes to the
architecture overview": update the §4 `POST /api/cart/items` row (request
body `{ "productId": "uuid" }` only; response item gains optional
`message`; `409 INSUFFICIENT_STOCK` narrowed to `availableQuantity == 0`);
update §2 (Frontend) to note the Add to Cart button's two disabled states.
Files: `docs/architecture-overview.md` (CHANGE).
FR/NFR: documentation only; keeps the overview accurate per its own §9 rule.
Depends on: T4, T9 (document the contract only once both sides implement
and verify it). Size: S.

## Blocked tasks

- **T2** blocked until **T1** finishes — needs the request/response DTOs.
- **T3** blocked until **T2** finishes — needs the add-to-cart logic to wire
  into the controller and error mapping.
- **T4** blocked until **T3** finishes — needs the finished controller to
  write integration tests against.
- **T6** blocked until **T5** finishes — needs `cartApi.addItem` to call.
- **T7** and **T8** blocked until **T6** finishes — both need
  `CartContext.addItem` and its per-product quantity helper.
- **T9** blocked until **T7** and **T8** finish — needs the finished Product
  page and cart badge to test against.
- **T10** blocked until **T4** and **T9** finish — the overview is only
  updated once the real, tested behavior on both sides matches what's being
  documented as the new baseline.

## Task dependency graph

```mermaid
flowchart LR
    T1 --> T2 --> T3 --> T4
    T5 --> T6 --> T7 --> T9
    T6 --> T8 --> T9
    T4 --> T10
    T9 --> T10
```
