# Architecture — ECART-4

## 1. Context and goals
Adds a true, confirmed, non-undoable remove action per cart line (FR-1–FR-8),
distinct from ECART-3's quantity-to-0 soft-remove/undo path — the two
removal mechanisms are intentionally separate per the agreed requirements
(FR-7: no Undo here).

## 2. Components touched
- **CartController** (CHANGED) — new `DELETE /api/cart/items/{itemId}` mapping.
- **CartService** (CHANGED) — new `removeItem(cartId, itemId)` method: finds the item, requires `item.isActive() == true` (else `404 CART_ITEM_NOT_FOUND`, same guard pattern as `changeQuantity`/`restoreItem`, so a line ECART-3 already soft-removed and left pending undo is never hard-deleted by this path), hard-removes the line, calls `cart.touch()` (same as every other cart-write method, so the `Cart`'s `@Version` increments and a concurrent write is detectable as `409 CONCURRENT_UPDATE`), no soft-remove/undo bookkeeping.
- **Cart** (domain, CHANGED) — new `removeItem(itemId)` method removing the matching entry from `items` (relies on existing `orphanRemoval = true` to delete the row, same mechanism `purgeExpiredRemovedItems` already uses).
- **CartPage** (frontend, CHANGED) — a trash/delete icon per line; an inline confirm/cancel prompt (no new modal component); an error message if removal fails.
- **CartContext** (CHANGED) — new `removeItem(itemId)` function: calls the API, replaces state on success; on failure, the error propagates and cart state is left untouched (FR-8, NFR-2).
- **cartApi.ts** (CHANGED) — new `removeItem(itemId)` wrapper for the DELETE call.

## 3. APIs added or changed
| Operation | Method and path | Request | Response | Errors |
| --- | --- | --- | --- | --- |
| Remove item | `DELETE /api/cart/items/{itemId}` — **NEW** (implements the contract already in the overview; no contract change) | none | `200 CartResponse` (no `removedItems`/`outOfStockItems` — no undo offered, FR-7) | `404 CART_ITEM_NOT_FOUND`, `409 CONCURRENT_UPDATE` (existing optimistic-lock behavior, reused unchanged) |

All other cart APIs are reused unchanged.

## 4. Data changes
None. Hard delete uses the existing `orphanRemoval = true` on `Cart.items`;
no new columns or migrations.

## 5. Sequence diagrams

**Main flow:**
```mermaid
sequenceDiagram
    participant UI as Cart page
    participant CS as CartService
    UI->>UI: Shopper clicks trash icon
    UI->>UI: Show inline confirm/cancel
    UI->>CS: DELETE /api/cart/items/{itemId} (on confirm)
    CS->>CS: find item, require isActive() (else 404), remove from cart, cart.touch()
    CS-->>UI: 200 CartResponse (line gone)
    UI->>UI: Update list, total, item count; empty-cart state if none left
```

**Error flow:**
```mermaid
sequenceDiagram
    participant UI as Cart page
    participant CS as CartService
    UI->>CS: DELETE /api/cart/items/{itemId} (on confirm)
    CS-->>UI: 404 CART_ITEM_NOT_FOUND / 409 CONCURRENT_UPDATE / 5xx
    UI->>UI: Item stays in cart; error message shown (FR-8)
```

## 6. Security and error handling
Reuses the existing JWT/guest-token identity resolution unchanged. `itemId`
path-variable validation is Spring's existing type-coercion behavior
(malformed UUID → 400), same as the other item endpoints. A failed removal
(any error) never mutates the cart — the write is one transaction,
consistent with the overview's existing rule — so FR-8's "item stays in
the cart" falls out of that rule automatically, with no new logic needed.

## 7. Risks, trade-offs and assumptions
- **Assumption:** hard-deleting the row (vs. soft-removing to `REMOVED`) is
  correct for "no Undo." If a future story wants removal analytics, this
  would need revisiting — accepted trade-off for now.
- **Risk (requirements.md edge case):** a concurrent `PATCH .../{itemId}`
  (ECART-3) and this `DELETE` on the same item/cart. Resolution: whichever
  transaction commits last simply sees the other's effect (item already
  gone → 404, or line already changed → removed anyway); if both touch the
  same `Cart` row's version, the existing `409 CONCURRENT_UPDATE` /
  frontend-reloads-cart behavior applies unchanged. No new concurrency
  mechanism needed.
- **Risk:** the confirmation UI is a simple inline prompt, not a
  dialog/modal component (none exists in the app yet) — kept deliberately
  simple per this project's past "don't overcomplicate" guidance.

## 8. FR/NFR coverage
| FR/NFR | Met by |
| --- | --- |
| FR-1, FR-2 | CartPage trash icon + inline confirm prompt |
| FR-3, FR-4 | CartPage confirm/cancel handlers; cancel is a pure no-op (no API call) |
| FR-5 | `DELETE` response's updated `CartResponse` (total, itemCount) |
| FR-6 | Existing empty-cart rendering in CartPage, unchanged |
| FR-7 | `removeItem` returns no `removedItems`; CartPage renders no Undo for this path |
| FR-8, NFR-2 | Transactional write; CartContext only calls `setCart` on success |
| NFR-1 | Synchronous request/response, same pattern as existing cart calls |
| NFR-3, NFR-4 | CartPage's existing responsive layout and inline-prompt styling (no new viewport-specific code needed) |

## 9. Proposed changes to the architecture overview
None — `docs/architecture-overview.md` §4 already documents this exact
`DELETE /api/cart/items/{itemId}` contract; this story implements it, it
doesn't change it.

## 10. Approval status
Approved on 2026-12-14.
