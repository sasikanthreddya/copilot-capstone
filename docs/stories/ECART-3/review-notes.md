# Review — ECART-3

Self-review of the implementation (`cart-service/`, `product-service/`,
`web/`) against `impl-plan.md`, `architecture.md`, `requirements.md`, and
the standard checklist: Correctness, Security, Error Handling, Test
Coverage, Code Clarity, DRY, Dependency Safety.

## Findings

| # | Area | Finding | Fix | Decision |
| --- | --- | --- | --- | --- |
| 1 | Test Coverage | `GlobalExceptionHandlerTest` didn't cover the new `CartItemNotFoundException` → `404 CART_ITEM_NOT_FOUND` mapping added for this story. | Added `mapsCartItemNotFoundTo404` test. | **Fixed** |
| 2 | Consistency with overview | `docs/architecture-overview.md` still showed ECART-2's *pre*-narrowed `POST /api/cart/items` contract (with a `quantity` field, no `message`, no `409 CONCURRENT_UPDATE`) — ECART-2's own impl-plan T10 was never actually applied, and ECART-3's architecture directly assumes the narrowed contract already exists. | Applied both ECART-2's and ECART-3's approved overview changes together (§2, §4, §5, §8), since the overview must reflect the real, current, tested behavior. | **Fixed** |
| 3 | Test Coverage | AC-5/NFR-3 ("a failed quantity-change attempt leaves the rest of the cart untouched") has no dedicated test, same category of gap as ECART-2's open transaction-safety finding. | Not written. | **Open — not fixed** |
| 4 | Test Coverage | ProductService's new `GET /api/products/{productId}/similar` endpoint (T7/T8) has no unit or integration test — `impl-plan.md` didn't list one, and none was added. | Not written. | **Open — not fixed** |

No other gaps found:

- **Correctness** — `CartServiceChangeQuantityTest` (9 cases) covers
  in-stock change, clamp, soft-remove, out-of-stock detection with
  suggestions, restore (success, clamp, insufficient stock, expired
  window), and item-not-found; behavior matches `architecture.md`.
- **Security** — unchanged from the overview's existing auth model; no new
  surface added.
- **Error Handling** — `400/404/409(stock)/409(CONCURRENT_UPDATE)` mapped
  and tested for both `PATCH .../{itemId}` and
  `POST .../{itemId}/restore`, per design-review Finding 1.
- **Code Clarity / DRY** — `changeQuantity` and `restoreItem` share the
  same lazy-purge and item-lookup pattern; the frontend's stale-response
  guard (design-review Finding 2) is centralized once in `CartContext`
  rather than duplicated per call site.
- **Dependency Safety** — no new third-party dependency; ProductService's
  new endpoint reuses its existing stack (Spring Data JPA query method).

## Requirements coverage

| Covered by tests | Not covered |
| --- | --- |
| FR-1–FR-4, FR-6, FR-8, FR-9, FR-10, FR-11; NFR-1, NFR-2; AC-1, AC-2, AC-3, AC-4, AC-7, AC-8, AC-9 | FR-5 (implicit, not directly tested), FR-7/AC-6 (frontend-only), NFR-3, NFR-4, AC-5 |

- **FR-1–FR-4, FR-8–FR-11; AC-1, AC-2, AC-3, AC-7, AC-9** — `CartServiceChangeQuantityTest`.
- **FR-10, AC-8** — `CartServiceChangeQuantityTest` (suggestion list) and
  `CartPage.test.tsx` (indicator + suggestions rendered).
- **FR-7, AC-6 (keystroke validation), the race-condition guard
  (design-review Finding 2)** — `CartPage.test.tsx`, verified at the
  frontend only (the backend simply processes whatever quantity it
  receives; the per-keystroke behavior and request sequencing are
  frontend concerns).
- **AC-5, NFR-3** — **not tested** (Finding 3, open).
- **NFR-4** (responsive/viewport) — **not tested**, same known gap as
  ECART-2.

## Result

Backend (`cd cart-service && mvn clean test`):
```
CartServiceAddItemTest          Tests run: 4
CartServiceChangeQuantityTest    Tests run: 9
GlobalExceptionHandlerTest       Tests run: 4
Tests run: 17, Failures: 0, Errors: 0
BUILD SUCCESS
```

Frontend (`cd web && npx vitest run`):
```
cartApi.test.ts          4 tests passed
CartContext.test.tsx     3 tests passed
ProductPage.test.tsx     5 tests passed
CartPage.test.tsx        6 tests passed
Test Files  4 passed (4)
     Tests  20 passed (20)
```

Finding 1 and 2 closed. Findings 3 and 4, and the "Not covered" items
above, are open, known gaps — carried forward rather than hidden.
Implementation considered reviewed, with those gaps recorded, and ready
for Step 7 (Verify).
