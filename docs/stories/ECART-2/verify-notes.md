# Verify — ECART-2

Checks the implementation against `requirements.md`'s acceptance criteria,
using the automated test suite as evidence.

## Test run

Backend (`cd cart-service && mvn clean test`):
```
CartServiceAddItemTest        Tests run: 4, Failures: 0, Errors: 0
GlobalExceptionHandlerTest     Tests run: 3, Failures: 0, Errors: 0
BUILD SUCCESS
```

Frontend (`cd web && npx vitest run`):
```
cartApi.test.ts         4 tests passed
CartContext.test.tsx    1 test passed
ProductPage.test.tsx    5 tests passed
Test Files  3 passed (3)
     Tests  10 passed (10)
```

## Acceptance criteria

| AC | Requirement | Verified by | Result |
| --- | --- | --- | --- |
| AC-1 | In-stock product not in cart → quantity 1, cart count +1 | `CartServiceAddItemTest` (not-in-cart case) | **Pass** |
| AC-2 | Product already in cart → quantity +1, no duplicate line | `CartServiceAddItemTest` (increment case) | **Pass** |
| AC-3 | At stock limit N, no further quantity increase permitted | `CartServiceAddItemTest` (clamp case); `ProductPage.test.tsx` (disabled-at-cart-limit) | **Pass** |
| AC-4 | Adding past the limit keeps cart at limit, shows remaining-stock message | `CartServiceAddItemTest` (clamp-with-message); `ProductPage.test.tsx` (clamp message) | **Pass** |
| AC-5 | Cart contents remain after sign-out/browser close | — | **Not verified** — no test added in this story; relies on the existing DB-backed cart and unchanged merge-on-sign-in rule (see `requirements.md` §7) |
| AC-6 | On successful add, confirmation shown and cart count updated | `ProductPage.test.tsx` (confirmation), `CartContext.test.tsx` | **Pass** |

## NFR check

| NFR | Verified? |
| --- | --- |
| NFR-1 prompt confirmation | Pass (frontend tests assert the toast appears immediately after the response) |
| NFR-2 inventory/cart consistency | Pass (CartContext always replaces state with the full server response) |
| NFR-3 persistence across sessions | Not verified — same gap as AC-5 |
| NFR-4 usable on desktop/mobile viewports | Not verified — no responsive/viewport test exists |
| NFR-5 failed add doesn't corrupt existing cart | Not verified — test was planned in `impl-plan.md` T4 but not written (recorded as open in `review-notes.md` Finding 2) |

## Result

5 of 6 acceptance criteria verified by automated tests; AC-5 (and the
related NFR-3) are not verified in this story, by design — they depend on
pre-existing, unchanged persistence behavior, not anything ECART-2 added.
NFR-4 and NFR-5 are open gaps, already recorded in `review-notes.md`, not
hidden here.

Implementation verified against the requirements it actually changes.
Ready for Step 8 (PR).
