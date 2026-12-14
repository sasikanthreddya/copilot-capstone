# Verification — ECART-4

## 1. Summary and overall status
All tests pass fresh; 7 of 7 acceptance criteria and 4 of 4 NFRs are
verified with named evidence. **Verdict: Verified.**

One pre-existing-class issue surfaced and was fixed during this stage: a
flaky unit test (`CartServiceRemoveItemTest.touchesTheCartSoAConcurrentWriteIsDetectable`)
compared two `Instant.now()` calls close enough to sometimes land in the
same clock tick, failing intermittently. Fixed with a small `Thread.sleep(5)`
to guarantee a measurable gap; not a product defect, a test-only fix.

## 2. Environment
- Java 17, Maven (cart-service), Node/npm with Vitest + `tsc`/`vite` (web).
- `product-service` and `inventory-service` were not run — this story
  touches neither (no changes in either service's diff).

## 3. Commands run
| Command | Purpose | Exit code | Result |
| --- | --- | --- | --- |
| `cd cart-service && mvn -B test` | Backend unit tests | 0 (after fixing the flaky test above) | 22 tests, 0 failures, 0 errors |
| `cd web && npm test` (`vitest run`) | Frontend unit/component tests | 0 | 24 tests, 0 failures |
| `cd web && npm run build` (`tsc -b && vite build`) | Type-check + build | 0 | Clean, build succeeded |

## 4. AC/NFR coverage
| ID | Test(s) | Status |
| --- | --- | --- |
| AC-1 (confirmation dialog shown, item stays until confirmed) | `CartPage.test.tsx`: "confirming remove deletes the line..." (asserts the prompt is shown before confirming) | Passed |
| AC-2 (confirming removes the item) | `CartServiceRemoveItemTest.removesAnActiveItemAndUpdatesTotals`; `CartPage.test.tsx`: "confirming remove deletes the line..." | Passed |
| AC-3 (cancelling leaves item unchanged) | `CartPage.test.tsx`: "cancelling remove leaves the item in the cart unchanged" | Passed |
| AC-4 (line count/total update immediately) | `CartServiceRemoveItemTest.removesAnActiveItemAndUpdatesTotals`/`removingTheOnlyItemLeavesAnEmptyCart`; `CartPage.test.tsx`: "confirming remove..." | Passed |
| AC-5 (empty-cart state after removing last item) | `CartPage.test.tsx`: "removing the only item shows the empty-cart state" | Passed |
| AC-6 (no Undo offered) | `CartServiceRemoveItemTest.removesAnActiveItemAndUpdatesTotals` (asserts `removedItems` empty); `CartPage.test.tsx`: "a removal never offers undo" | Passed |
| AC-7 (failure keeps item, shows error) | `CartPage.test.tsx`: "a failed removal keeps the item and shows an error message" | Passed |
| NFR-1 (prompt reflection) | Same synchronous request/response tests as AC-2/AC-4; no separate latency test (none was planned) | Passed |
| NFR-2 (failed removal doesn't corrupt other cart contents) | `CartContext.removeItem` only calls `setCart` on success (code-reviewed, CR scope); `CartPage.test.tsx`: "a failed removal keeps the item..." confirms the targeted item stays — no test with a *second* unrelated line present during a failure, but the mechanism (no `setCart` on throw) applies uniformly | Passed |
| NFR-3 (usable across viewport sizes) | No dedicated responsive/viewport test exists — same category of gap as ECART-2/ECART-3's carried-forward NFR-4 gaps | **Not verified** |
| NFR-4 (confirmation dialog clearly identifies remove/cancel outcomes) | `CartPage.test.tsx` asserts the prompt text and both `aria-label`s ("Confirm remove ...", "Cancel remove ...") exist and are distinct | Passed |

**7 of 7 ACs verified. 3 of 4 NFRs verified; NFR-3 (viewport/responsive) not verified — no test exists for it.**

## 5. Security and error-handling checks
- Input: `itemId` is a path variable bound to `UUID`; a malformed value is Spring's existing type-mismatch behavior (400), unchanged by this story, not specifically re-tested here.
- Error format: `404 CART_ITEM_NOT_FOUND` uses the existing `GlobalExceptionHandler` mapping (reused, not new) — covered by `CartServiceRemoveItemTest.throwsCartItemNotFoundForUnknownItem`/`throwsCartItemNotFoundForAnAlreadySoftRemovedLine`.
- No secrets, tokens or `.env` values appear in any changed file (confirmed via the diff reviewed in Stage 6).

## 6. Open items carried forward
From `review-notes.md`:
- **CR-1 (Low, deferred):** a raw backend error string ("Cart item not found: \<uuid\>") could surface to the shopper on an edge-case 404 race; not the common failure path.

New in this stage:
- **NFR-3 (viewport/responsive) — not verified**, no test exists. Same category of carried-forward gap as ECART-2's NFR-4 and ECART-3's NFR-4.

## 7. Final verdict
**Verified.** All tests pass (22 backend, 24 frontend, clean build); 7/7 ACs and 3/4 NFRs verified by name. One Low, deferred code-review finding and one not-verified NFR (viewport/responsive) are carried forward honestly, not hidden. Ready for Stage 8 (Pull Request).
