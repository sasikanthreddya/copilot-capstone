# Review — ECART-2

Self-review of the implementation (`cart-service/`, `web/`) against
`impl-plan.md`, `architecture.md`, `requirements.md`, and the standard
checklist: Correctness, Security, Error Handling, Test Coverage, Code
Clarity, DRY, Dependency Safety.

## Findings

| # | Area | Finding | Fix | Decision |
| --- | --- | --- | --- | --- |
| 1 | Test Coverage | `impl-plan.md` T4 lists a concurrent-update conflict test, but no test covered the `OptimisticLockingFailureException` → `409 CONCURRENT_UPDATE` mapping added in `design-review.md` Finding 2. | Added `GlobalExceptionHandlerTest` (3 cases: `404 PRODUCT_NOT_FOUND`, `409 INSUFFICIENT_STOCK` with `availableQuantity` detail, `409 CONCURRENT_UPDATE`). | **Fixed** |
| 2 | Test Coverage | `impl-plan.md` T4 also lists a transaction-safety test ("a failed add leaves existing cart lines untouched"), but no such test exists in `CartServiceAddItemTest`. | Not written. | **Open — not fixed** |

No other gaps found:

- **Correctness** — `CartServiceAddItemTest` covers all four add-to-cart
  paths from `impl-plan.md` T2 (not-in-cart, increment, clamp, zero-stock
  reject); behavior matches `architecture.md`.
- **Security** — unchanged from the overview's existing auth model; no new
  surface added.
- **Error Handling** — `400/404/409(stock)/409(CONCURRENT_UPDATE)` all
  mapped and tested after the fix above.
- **Code Clarity / DRY** — single `CartService.addItem` method, no
  duplicated clamp logic between backend and frontend.
- **Dependency Safety** — no new third-party dependency introduced beyond
  what the overview's tech stack already lists (Spring Web/Data
  JPA/Validation, MySQL Connector/J, Flyway).

## Requirements coverage

Cross-checked against `requirements.md`'s FR/NFR/AC list:

| Covered by tests | Not covered |
| --- | --- |
| FR-1–FR-5, FR-7; NFR-1, NFR-2; AC-1, AC-2, AC-3, AC-4, AC-6 | FR-6, NFR-3, NFR-4, NFR-5, AC-5 |

- **FR-1–FR-5, AC-1/AC-2/AC-4** (add, increment, clamp, reject at zero
  stock) — `CartServiceAddItemTest`.
- **FR-7, AC-3, AC-6** (confirmation, cart count, disable at stock limit) —
  `ProductPage.test.tsx`, `CartContext.test.tsx`.
- **FR-6, NFR-3, AC-5** (cart persists after sign-out / browser close) —
  **not tested in this story.** Relies entirely on the existing DB-backed
  cart and the unchanged merge-on-sign-in rule (`requirements.md` §7
  Clarifications); ECART-2 added no new persistence behavior to test.
- **NFR-4** (usable on desktop and mobile viewports) — **not tested.** No
  responsive/viewport test exists for the Product page.
- **NFR-5** (a failed add doesn't corrupt existing cart contents) — **not
  tested** (see Finding 2 above).

## Scope note

`impl-plan.md` T4 also named a Testcontainers-based `CartControllerAddItemIT`.
That test was written, run successfully once Docker became available, and
then removed by project decision to keep the test suite to plain Mockito
unit tests only, matching the "follow the document steps, nothing extra"
direction. Current coverage is `CartServiceAddItemTest` (4 tests) and
`GlobalExceptionHandlerTest` (3 tests).

## Result

Backend (`cd cart-service && mvn test`):
```
Tests run: 7, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Frontend (`cd web && npx vitest run`):
```
Test Files  3 passed (3)
     Tests  10 passed (10)
```

Finding 1 closed. Finding 2 and the "Not covered" items above are open,
known gaps — carried forward rather than hidden. Implementation considered
reviewed, with those gaps recorded, and ready for Step 7 (Verify).
