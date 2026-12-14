# Implementation Plan — ECART-4

## 1. Context
Jira key: ECART-4 ("Remove an item from the cart"). Sources:
`docs/stories/ECART-4/requirements.md`, `architecture.md` (as amended in
Stage 3), `design-review.md`. No changes to
`docs/architecture-overview.md` are needed (architecture.md §9: None), so
no overview-update task is included.

## 2. Tasks

| Task | Priority | Size | Description | Files | FR/NFR | Depends on | Acceptance check | Tests | Status |
|---|---|---|---|---|---|---|---|---|---|
| T1 | P0 | S | `Cart.removeItem(itemId)` — remove the matching entry from `items`, relying on existing `orphanRemoval = true` to delete the row (same mechanism `purgeExpiredRemovedItems` already uses) | `cart-service/src/main/java/com/ecart/cartservice/domain/Cart.java` | supports FR-3,5,6 | — | Removing an item deletes it from the in-memory/persisted list | Covered by T7 (service-level) | Not started |
| T2 | P0 | S | `CartService.removeItem(cartId, itemId)` — load cart, find item, require `item.isActive() == true` else throw `CartItemNotFoundException` (DR-1), call `Cart.removeItem`, call `cart.touch()` (DR-2), return `cartMapper.toResponse(cart, Map.of(), List.of(), List.of())` | `cart-service/.../service/CartService.java` | FR-3,5,7,8; NFR-2 | T1 | Active item removed and `200`; missing/inactive item throws `CartItemNotFoundException` | T7 | Not started |
| T3 | P0 | S | `CartController` — new `@DeleteMapping("/items/{itemId}")`, reusing the existing `withGuestTokenHeader` helper | `cart-service/.../controller/CartController.java` | FR-1,2 (endpoint the UI calls) | T2 | `DELETE /api/cart/items/{itemId}` returns `200 CartResponse` or `404 CART_ITEM_NOT_FOUND` | Covered by T7 (service-level; no controller-level tests exist elsewhere in this repo either, same pattern) | Not started |
| T4 | P1 | S | `cartApi.removeItem(itemId)` — `fetch` DELETE wrapper, same auth-header/response-handling pattern as the existing wrappers | `web/src/api/cartApi.ts` | FR-1,2 | T3 | Returns the updated `CartResponse` on success; throws `ApiError` on failure | T8 | Not started |
| T5 | P1 | S | `CartContext.removeItem(itemId)` — calls `cartApi.removeItem`, `setCart` on success; on failure, the thrown error propagates and cart state is left untouched (FR-8, NFR-2) | `web/src/context/CartContext.tsx` | FR-5,8; NFR-2 | T4 | Success replaces cart state; failure leaves it unchanged and re-throws | T8 | Not started |
| T6 | P1 | M | `CartPage` — trash/delete icon per line; inline confirm/cancel prompt (no new modal component); `handleRemove` wraps `removeItem` in try/catch and calls the existing `notify('error', ...)` on failure (resolves DR-3) | `web/src/pages/CartPage.tsx` | FR-1–8; NFR-1,3,4 | T5 | Click → confirm shown; confirm → removed; cancel → unchanged, no API call; failure → item stays, error shown; last item removed → empty-cart state | T8 | Not started |
| T7 | P0 | M | `CartServiceRemoveItemTest` — active item removed successfully; missing item → 404; already-soft-removed (ECART-3, undo-pending) item → 404, not hard-deleted (DR-1); `cart.touch()`/version bumps on success (DR-2) | `cart-service/src/test/java/com/ecart/cartservice/service/CartServiceRemoveItemTest.java` (new) | FR-3,5,7,8; NFR-2 | T2 | All listed cases pass | — (this is the test task) | Not started |
| T8 | P1 | M | Extend frontend tests: `CartPage.test.tsx` — confirm removes line + updates total (AC-1,2,4), cancel leaves item (AC-3), removing last item shows empty state (AC-5), no Undo rendered for this path (AC-6), failure keeps item + shows error (AC-7); `CartContext.test.tsx` — `removeItem` replaces state on success | `web/src/pages/CartPage.test.tsx`, `web/src/context/CartContext.test.tsx` | FR-1–8; NFR-1–4 | T6 | All listed cases pass | — (this is the test task) | Not started |

No task updates `docs/architecture-overview.md` — none is needed per `architecture.md` §9.

## 3. Dependency order
T1 → T2 → T7 → T3 → T4 → T5 → T6 → T8

(T7 can run immediately after T2, in parallel with starting T3; T3 itself has no dedicated test task beyond T7's service-level coverage, consistent with how the existing `addItem`/`changeQuantity`/`restoreItem` endpoints are tested.)

## 4. Blocked tasks
None. Every task's dependency is a real, already-implemented foundation (`Cart`'s existing `orphanRemoval`, `CartItem.isActive()`, the existing `CartMapper`/`CartIdentityResolver`/`Notifications` components) or an earlier task in this plan.

## 5. Dependency graph
```mermaid
flowchart LR
    T1 --> T2
    T2 --> T7
    T2 --> T3
    T3 --> T4
    T4 --> T5
    T5 --> T6
    T6 --> T8
```

## 6. Testing strategy
- **Unit (backend):** T7 — `CartServiceRemoveItemTest`, covering the active-item guard (DR-1), the 404 path, and the version-bump-on-touch expectation (DR-2).
- **Unit/component (frontend):** T8 — `CartPage.test.tsx` covers every AC (confirm/cancel/empty-state/no-undo/failure); `CartContext.test.tsx` covers the new `removeItem` context function in isolation.
- **Edge cases:** already-removed item (double confirm / stale state) → 404, not a new UI error class, consistent with ECART-3's existing `CartItemNotFoundException` handling (no new `GlobalExceptionHandler` mapping needed — the exception already exists and is already mapped).
- No new controller-level or integration tests are planned, consistent with this repo's existing pattern for the other cart-item endpoints (service-level tests are the standard here).

## 7. Traceability
| FR/NFR | Task(s) |
| --- | --- |
| FR-1, FR-2 | T3, T6 |
| FR-3 | T2 |
| FR-4 | T6 |
| FR-5 | T1, T2, T6 |
| FR-6 | T6 (reuses existing empty-cart rendering) |
| FR-7 | T2 (no `removedItems` returned) |
| FR-8 | T2, T5, T6, T7 |
| NFR-1 | T6 (synchronous request/response) |
| NFR-2 | T2, T5, T7 |
| NFR-3, NFR-4 | T6 (existing responsive layout/styling) |

## 8. Risks and assumptions
- Assumes the existing `Notifications`/`useNotifications` component (already used in `CartPage` for ECART-3's clamp/out-of-stock messages) is reused as-is for FR-8's error message — no new notification mechanism needed.
- DR-3 (Low, deferred from Stage 3) is resolved by T6's explicit try/catch/notify requirement.
- No `impl-plan.md` task updates `docs/architecture-overview.md`, since `architecture.md` §9 lists no overview changes.

## 9. Approval status
Approved on 2026-12-14.
