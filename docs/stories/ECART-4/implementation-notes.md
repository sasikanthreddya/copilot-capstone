# Implementation Notes — ECART-4

## 1. Tasks completed and open
All 8 approved tasks (T1–T8) are complete. No tasks remain open.

## 2. Summary of changes
Added a true, confirmed, non-undoable "Remove from cart" action, distinct
from ECART-3's quantity-to-0 soft-remove/undo path:

- Backend: `Cart.removeItem`, `CartService.removeItem` (requires the item
  be `ACTIVE`, else `404 CART_ITEM_NOT_FOUND`; calls `cart.touch()`),
  and a new `DELETE /api/cart/items/{itemId}` controller mapping.
- Frontend: a trash icon per cart line with an inline confirm/cancel
  prompt (no new modal component), `CartContext.removeItem`,
  `cartApi.removeItem`, and an `'error'` notification kind for FR-8's
  failure message.

## 3. Files added, changed or deleted
**Added:**
- `cart-service/src/test/java/com/ecart/cartservice/service/CartServiceRemoveItemTest.java`
- `docs/stories/ECART-4/architecture.md`, `design-review.md`, `impl-plan.md`, `workflow-session.json`

**Changed:**
- `cart-service/src/main/java/com/ecart/cartservice/controller/CartController.java` (T3)
- `cart-service/src/main/java/com/ecart/cartservice/domain/Cart.java` (T1)
- `cart-service/src/main/java/com/ecart/cartservice/service/CartService.java` (T2)
- `web/src/api/cartApi.ts` (T4)
- `web/src/context/CartContext.tsx`, `CartContext.test.tsx` (T5, T8)
- `web/src/pages/CartPage.tsx`, `CartPage.test.tsx` (T6, T8)
- `web/src/components/Notifications.tsx` — added an `'error'` notification kind (small, in-scope addition needed for FR-8's error message)
- `docs/stories/ECART-4/requirements.md` — rewritten during Stage 1 to match the pre-existing agreed-requirements Jira comment (see checkpoint exception log)

## 4. Commands run, with exit codes and real results
- `cd cart-service && mvn -q clean test` → exit 0. All 4 suites, 22 tests, 0 failures/0 errors:
  `GlobalExceptionHandlerTest` (4), `CartServiceAddItemTest` (4),
  `CartServiceChangeQuantityTest` (9), `CartServiceRemoveItemTest` (5, new).
- `cd web && npx vitest run` → exit 0. 4 files, 24 tests, 0 failures:
  `cartApi.test.ts` (4), `CartContext.test.tsx` (4, +1 new),
  `ProductPage.test.tsx` (5), `CartPage.test.tsx` (11, +5 new).
- `cd web && npm run build` (`tsc -b && vite build`) → exit 0, clean type-check, build succeeded (146.39 kB / 47.33 kB gzip).
- `git status --short` (repo root) → reviewed; every changed/added file is in scope for this story, no secrets.

## 5. Deviations from the plan, and who approved them
None from `impl-plan.md`'s T1–T8 scope. One deviation happened earlier, in
Stage 1 (before this implementation stage): the first `requirements.md`
draft conflicted with a pre-existing agreed-requirements Jira comment;
the user chose the pre-existing version, and `requirements.md` was
rewritten to match it before Stage 2 began. Recorded in
`workflow-session.json`'s `exceptions` array.

## 6. Open blockers
None.
