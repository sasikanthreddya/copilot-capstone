# Design Review — ECART-4

## 1. Scope and artifacts reviewed
`docs/architecture-overview.md`, `docs/stories/ECART-4/requirements.md`,
`docs/stories/ECART-4/architecture.md`, and the real code of
`CartController`, `CartService`, `Cart`, `CartItem`, `CartPage.tsx`,
`CartContext.tsx`, `cartApi.ts`.

## 2. Summary and overall recommendation
The design is sound and reuses existing components, the error format and
identity resolution without inventing anything new. Two Medium gaps were
found and fixed directly in `architecture.md` before implementation.
**Recommendation: proceed to Implementation Planning.**

## 3. Findings table
| ID | Severity | Area | Evidence | Impact | Recommended fix | Blocker/Risk | Decision | Status |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| DR-1 | Medium | Component responsibilities / data integrity | `architecture.md`'s original `removeItem` description had no active-item guard; `changeQuantity`/`restoreItem` both guard with `item.isActive()` | A stale trash-icon click on a line ECART-3 already soft-removed (undo pending) could hard-delete it, silently breaking that item's Undo | Require `item.isActive() == true` before deleting, else `404 CART_ITEM_NOT_FOUND` | Risk (fixed by amending the doc, not a blocker) | Accepted | Resolved |
| DR-2 | Medium | Error handling / concurrency | `architecture.md`'s error table claims `409 CONCURRENT_UPDATE` applies to the new `DELETE`, but that only holds if `removeItem` calls `cart.touch()` to bump `Cart`'s `@Version`; the original draft didn't state this | The claimed concurrency-conflict detection wouldn't actually happen if `cart.touch()` were omitted during implementation | State explicitly that `removeItem` calls `cart.touch()`, same as every other cart-write method | Risk (fixed by amending the doc, not a blocker) | Accepted | Resolved |
| DR-3 | Low | Error handling (frontend) | `architecture.md` §6 doesn't spell out that `CartPage` must catch a thrown error from `removeItem` and call its existing notification helper to satisfy FR-8's "display an error message" | Minor completeness gap; implementer could miss the explicit catch/notify step | Call out explicitly in the implementation plan (Stage 4) that `handleRemove` wraps the `removeItem` call in try/catch and calls `notify('error', ...)` on failure | Risk (deferred to planning, not the architecture doc) | Accepted | Deferred to Stage 4 |

## 4. User decisions on each Critical, High and Medium finding
- **DR-1 (Medium):** Accepted. Fixed in `architecture.md`.
- **DR-2 (Medium):** Accepted. Fixed in `architecture.md`.

## 5. Agreed design decisions and changes made to architecture.md
- `CartService.removeItem` now explicitly requires `item.isActive() == true` before deleting, mirroring `changeQuantity`/`restoreItem`'s existing guard (DR-1).
- `CartService.removeItem` now explicitly states it calls `cart.touch()`, guaranteeing the claimed `409 CONCURRENT_UPDATE` behavior is real, not assumed (DR-2).
- The main-flow sequence diagram was updated to show the `isActive()` guard explicitly.

Re-checked against `requirements.md` after these changes: FR-1–FR-8, NFR-1–NFR-4 all still map cleanly to the (now more precise) design; no new gaps introduced.

## 6. Accepted or deferred risks
- **DR-3 (Low, deferred):** explicit try/catch + error-notification wiring for FR-8 is deferred to the Implementation Plan (Stage 4) rather than written into the architecture doc, since it's an implementation detail of an already-described error-handling rule, not a new design decision.
- Concurrent `PATCH .../{itemId}` (ECART-3) and this `DELETE` on the same item: accepted as covered by existing, unchanged `409 CONCURRENT_UPDATE` behavior — no new mechanism needed (per `architecture.md` §7).
- The confirmation UI being a simple inline prompt rather than a modal component: accepted as an intentional simplicity trade-off (per `architecture.md` §7), consistent with this project's prior "don't overcomplicate" guidance.

## 7. Open questions
None remaining.

## 8. Final review status
**Passed**, with two Medium findings resolved directly in `architecture.md` and one Low finding deferred to Stage 4. No open Critical or High blockers. Ready for Implementation Planning.
