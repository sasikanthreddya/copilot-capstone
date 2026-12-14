# Code Review — ECART-4

## 1. Scope
Branch `feature/ecart-4-remove-item-from-cart`, working-tree diff (not yet
committed) of:
`cart-service/src/main/java/com/ecart/cartservice/controller/CartController.java`,
`.../domain/Cart.java`, `.../service/CartService.java`,
`cart-service/src/test/.../CartServiceRemoveItemTest.java` (new),
`web/src/api/cartApi.ts`, `web/src/components/Notifications.tsx`,
`web/src/context/CartContext.tsx` + test, `web/src/pages/CartPage.tsx` + test.

## 2. Summary and recommendation
The implementation matches `architecture.md` (as amended in design review)
and `impl-plan.md` exactly: a confirmed, non-undoable remove, reusing
existing components and conventions, with both design-review fixes
(DR-1, DR-2) verifiably present in the code. One Low finding (a raw
backend error string shown on an edge-case 404). **Recommendation:
Approved.**

## 3. Result by area
| Area | Result |
| --- | --- |
| 1. Correctness | Passed |
| 2. Security | Passed |
| 3. Error handling | Passed |
| 4. Test coverage | Passed |
| 5. Code clarity | Passed |
| 6. DRY | Passed |
| 7. Dependency safety | Passed (no `pom.xml`/`package.json` changes) |
| 8. Workflow configuration | Not Applicable — no `.github/agents`/`SDLCWorkflowConfig.json` files in scope for this story |
| 9. AI-generated PR identification | Not Applicable — Stage 8 (Pull Request) not yet started |

## 4. Findings table
| ID | Severity | Area | File:line | Evidence | Impact | Recommended fix | Status |
| --- | --- | --- | --- | --- | --- | --- | --- |
| CR-1 | Low | Error handling (UX) | `web/src/pages/CartPage.tsx` (`handleConfirmRemove`) | On a `404 CART_ITEM_NOT_FOUND` (e.g. a double-confirm race), the raw backend message ("Cart item not found: \<uuid\>") is shown verbatim via `notify('error', ...)`, since `handleConfirmRemove` falls back to `error.message` for any `ApiError` | Minor: a technical string reaches the shopper on an edge case, not a functional bug — FR-8's "display an error message" is still satisfied | Map `404`/`CART_ITEM_NOT_FOUND` to a friendlier message in `handleConfirmRemove`, or leave as-is since it's an edge case, not the common failure path | Deferred |

No Critical, High or Medium findings — none need a user accept/reject decision.

## 5. Test coverage check (impl-plan.md cross-check)
Every test `impl-plan.md` named for T7 and T8 was actually written, not
just described:
- T7 (`CartServiceRemoveItemTest`): active removal ✓, missing item → 404 ✓, already-soft-removed item → 404/not hard-deleted (DR-1) ✓, `cart.touch()` version-bump (DR-2) ✓ — plus one extra case (empty-cart total) beyond the plan.
- T8 (`CartPage.test.tsx`, `CartContext.test.tsx`): confirm removes + updates total (AC-1,2,4) ✓, cancel leaves item (AC-3) ✓, empty-cart state (AC-5) ✓, no undo offered (AC-6) ✓, failure keeps item + shows error (AC-7) ✓, `CartContext.removeItem` state replacement ✓.

## 6. Test results
| Command | Exit code | Result |
| --- | --- | --- |
| `cd cart-service && mvn -B test` | 0 | 22 tests, 0 failures, 0 errors (`GlobalExceptionHandlerTest`:4, `CartServiceAddItemTest`:4, `CartServiceChangeQuantityTest`:9, `CartServiceRemoveItemTest`:5) |
| `cd web && npm test` (`vitest run`) | 0 | 24 tests, 0 failures (`cartApi.test.ts`:4, `CartContext.test.tsx`:4, `ProductPage.test.tsx`:5, `CartPage.test.tsx`:11) |
| `cd web && npm run build` | 0 | Clean `tsc -b` type-check; `vite build` succeeded |
| `product-service tests`, `inventory-service tests` | — | Not run — out of scope; this story touches neither service |

## 7. Open risks and limitations
- CR-1 (Low, deferred): raw `404` error text on an edge-case race, not the common path.
- Carried from `design-review.md`: the concurrent `PATCH`/`DELETE` race on the same item relies on existing, unchanged `409 CONCURRENT_UPDATE` behavior — accepted, not newly tested here (no new mechanism was introduced, so no new test was required).
- Carried from `design-review.md` (DR-3, resolved): explicit try/catch/notify wiring for FR-8 — confirmed present in `handleConfirmRemove`.

## 8. Final status
**Approved.** No Critical/High/Medium findings; one Low finding deferred, not blocking. Ready for Verification (Stage 7).
