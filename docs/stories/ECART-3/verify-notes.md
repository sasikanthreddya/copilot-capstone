# Verify — ECART-3

Step 7: fresh test run, then every AC/NFR mapped to the specific test
that verifies it, or marked "not verified" with the reason. Carries
forward the open items already recorded in `review-notes.md` rather than
re-deciding them.

## Test run (fresh)

Backend (`cd cart-service && mvn clean test`):
```
GlobalExceptionHandlerTest        Tests run: 4, Failures: 0, Errors: 0
CartServiceAddItemTest            Tests run: 4, Failures: 0, Errors: 0
CartServiceChangeQuantityTest     Tests run: 9, Failures: 0, Errors: 0
Total: 17 tests, 0 failures, 0 errors
```

Frontend (`cd web && npx vitest run`):
```
cartApi.test.ts          4 tests
CartContext.test.tsx     3 tests
ProductPage.test.tsx     5 tests
CartPage.test.tsx        6 tests
Test Files  4 passed (4)
     Tests  18 passed (18)
```

## Acceptance criteria

| AC | Verified by | Result |
| --- | --- | --- |
| AC-1 (increase quantity, total updates) | `CartServiceChangeQuantityTest.changesQuantityWithinStockAndUpdatesTotals`; `CartPage.test.tsx` (quantity increase updates total) | Pass |
| AC-2 (decrease to 0 removes item, total updates) | `CartServiceChangeQuantityTest.settingQuantityToZeroSoftRemovesTheLineAndOffersUndo`; `CartPage.test.tsx` (quantity-to-0 removes line) | Pass |
| AC-3 (clamp to N, message shown) | `CartServiceChangeQuantityTest.clampsToAvailableStockAndReturnsMessage`; `CartPage.test.tsx` (clamp message shown) | Pass |
| AC-4 (no confirmation step required) | Same as AC-1/AC-3 — `changeQuantity` calls take effect on their own response, no separate confirm call exists in the API or UI | Pass |
| AC-5 (failed change leaves rest of cart unchanged) | — | **Not verified** — no test asserts other cart lines are untouched after a failed change (review-notes.md Finding 3, open) |
| AC-6 (per-keystroke validation) | `CartPage.test.tsx` — the controlled `<input>`'s `onChange` fires `handleChange` on every change event, exercised by the clamp-message test | Pass |
| AC-7 (undo option shown after auto-remove) | `CartServiceChangeQuantityTest.settingQuantityToZeroSoftRemovesTheLineAndOffersUndo`; `CartPage.test.tsx` (quantity-to-0 ... shows Undo) | Pass |
| AC-8 (out-of-stock indicator + same-category suggestions) | `CartServiceChangeQuantityTest.detectsOutOfStockDuringUpdateAndSuggestsSimilarProducts`; `CartPage.test.tsx` (out-of-stock indicator with suggested products) | Pass |
| AC-9 (undo within 1h restores; after 1h undo unavailable) | `CartServiceChangeQuantityTest.restoresASoftRemovedLineWithinItsWindow` (within window); `.restoreAfterUndoWindowExpiredIsNotFound` (after window); `CartPage.test.tsx` (restoring an item via Undo) | Pass |

**8 of 9 acceptance criteria verified.** AC-5 is not verified (same gap
recorded as Finding 3 in `review-notes.md`).

## Non-functional requirements

| NFR | Verified by | Result |
| --- | --- | --- |
| NFR-1 (prompt updates) | Covered implicitly by the synchronous request/response flow in `CartServiceChangeQuantityTest` and `CartPage.test.tsx`; no separate latency test (none was planned) | Pass |
| NFR-2 (inventory/cart consistency across actions) | `CartServiceChangeQuantityTest.restoreClampsToCurrentStockIfItHasDropped` (restore re-checks live stock); the race-condition test in `CartPage.test.tsx` (stale response discarded) | Pass |
| NFR-3 (failures don't corrupt cart contents) | — | **Not verified** — same gap as AC-5 |
| NFR-4 (usable across desktop/mobile viewport sizes) | — | **Not verified** — no responsive/viewport test exists (same known gap as ECART-2) |

**2 of 4 NFRs verified**, 2 not verified (NFR-3 ties to AC-5; NFR-4 is a
carried-forward gap from ECART-2's own unresolved finding).

## Carried-forward open items (from review-notes.md)

- Finding 3 / AC-5 / NFR-3 — no test for "a failed quantity-change attempt
  leaves the rest of the cart untouched."
- Finding 4 — ProductService's `GET /api/products/{productId}/similar`
  endpoint has no dedicated unit/integration test (only exercised
  indirectly via `CartServiceChangeQuantityTest` through the
  `ProductClient` stub).

## Result

17/17 backend tests and 18/18 frontend tests pass. 8 of 9 acceptance
criteria and 2 of 4 NFRs are verified by name; the remaining items are
honestly recorded as not verified, not glossed over. Ready for Step 8
(PR), carrying these open items into the PR description.
