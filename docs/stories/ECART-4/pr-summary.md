# Pull Request — ECART-4

## 1. PR title and label
**Title:** `[AI-generated] ECART-4: Remove an item from the cart`
**Label:** `ai-generated`

## 2. Full PR description

### Summary
ECART-4 adds a confirmed, non-undoable way to remove an item from the
cart: a trash icon per line, a confirmation prompt, and immediate
total/count updates on confirm — deliberately distinct from ECART-3's
quantity-to-0 soft-remove/undo path, per the story's agreed requirements
(no Undo here).

### Changes Made
- **CartService (backend):** `Cart.removeItem` (hard-delete via existing
  `orphanRemoval`), `CartService.removeItem` (requires the item be
  `ACTIVE` else `404 CART_ITEM_NOT_FOUND`; calls `cart.touch()` so a
  concurrent write is detectable as `409 CONCURRENT_UPDATE`), new
  `DELETE /api/cart/items/{itemId}` controller mapping — implementing a
  contract `docs/architecture-overview.md` already documented but no
  story had built yet.
- **Frontend:** a trash icon per cart line with an inline confirm/cancel
  prompt (no new modal component), `CartContext.removeItem`,
  `cartApi.removeItem`, and a new `'error'` notification kind so a failed
  removal can show a message (FR-8).
- **Tests:** `CartServiceRemoveItemTest` (5 new backend tests); 5 new
  `CartPage.test.tsx` cases and 1 new `CartContext.test.tsx` case.
- **Docs:** full ECART-4 story artifacts (`requirements.md` through
  `verify-notes.md`), reusing/correcting the already-existing
  `DELETE /api/cart/items/{itemId}` entry in
  `docs/architecture-overview.md` (no overview changes were needed).

### Test Evidence
- Backend (`mvn -B test`, `cart-service`): **22/22 passing**
  (`GlobalExceptionHandlerTest`:4, `CartServiceAddItemTest`:4,
  `CartServiceChangeQuantityTest`:9, `CartServiceRemoveItemTest`:5).
- Frontend (`npm test`, `web`): **24/24 passing**
  (`cartApi.test.ts`:4, `CartContext.test.tsx`:4, `ProductPage.test.tsx`:5,
  `CartPage.test.tsx`:11).
- `npm run build` (`tsc -b && vite build`): clean type-check, build succeeded.
- 7/7 acceptance criteria and 3/4 NFRs verified by name — see
  `verify-notes.md`.

### Known Limitations
- **CR-1 (Low, deferred):** a raw backend error string ("Cart item not
  found: \<uuid\>") could surface to the shopper on an edge-case 404 race
  (e.g. a double-confirm); not the common failure path.
- **NFR-3 (not verified):** no responsive/viewport test exists for the
  removal control or confirmation prompt — same category of
  carried-forward gap as ECART-2/ECART-3's own NFR-4 gaps.
- The concurrent `PATCH .../{itemId}` (ECART-3) vs. this `DELETE` race on
  the same item relies on existing, unchanged `409 CONCURRENT_UPDATE`
  behavior — accepted in design review, not independently tested here
  (no new mechanism was introduced).

### Reviewer Checklist
- [ ] AC-1: trash icon shows a confirmation prompt; item stays until confirmed
- [ ] AC-2: confirming removes the item
- [ ] AC-3: cancelling leaves the item unchanged, no API call made
- [ ] AC-4: cart line count and total update immediately after removal
- [ ] AC-5: removing the last item shows the empty-cart state
- [ ] AC-6: no Undo is ever offered after this kind of removal
- [ ] AC-7: a failed removal keeps the item and shows an error message
- [ ] Implementation matches `architecture.md` and the architecture overview
- [ ] Secrets and sensitive values are excluded (confirmed in Stage 6)
- [ ] Error handling and invalid-input cases are covered
- [ ] Unit and integration test results reviewed
- [ ] Known Limitations above are accurate and acceptable to leave open
- [ ] Source (`feature/ecart-4-remove-item-from-cart`) and target (`main`) branches and the file list below match the diff

## 3. Changelog entry
No existing `CHANGELOG.md` was found in the repository, so none is added;
this PR description's Summary/Changes Made sections serve as the record
of this change.

## 4. Source and target branches
- Source: `feature/ecart-4-remove-item-from-cart`
- Target: `main`

## 5. Exact file list
**Added:**
- `cart-service/src/test/java/com/ecart/cartservice/service/CartServiceRemoveItemTest.java`
- `docs/stories/ECART-4/architecture.md`
- `docs/stories/ECART-4/design-review.md`
- `docs/stories/ECART-4/impl-plan.md`
- `docs/stories/ECART-4/implementation-notes.md`
- `docs/stories/ECART-4/review-notes.md`
- `docs/stories/ECART-4/verify-notes.md`
- `docs/stories/ECART-4/workflow-session.json`
- `docs/stories/ECART-4/pr-summary.md` (this file)

**Changed:**
- `cart-service/src/main/java/com/ecart/cartservice/controller/CartController.java`
- `cart-service/src/main/java/com/ecart/cartservice/domain/Cart.java`
- `cart-service/src/main/java/com/ecart/cartservice/service/CartService.java`
- `docs/stories/ECART-4/requirements.md`
- `web/src/api/cartApi.ts`
- `web/src/components/Notifications.tsx`
- `web/src/context/CartContext.tsx`, `CartContext.test.tsx`
- `web/src/pages/CartPage.tsx`, `CartPage.test.tsx`

## 6. Readiness status and open blockers
**Ready.** No open Critical or High findings. Open items are the
Known Limitations listed above (all Low/Not-verified, none blocking).

## 7. Commit hash and PR URL
Not yet created — pending explicit authorization for commit, push and PR creation.
