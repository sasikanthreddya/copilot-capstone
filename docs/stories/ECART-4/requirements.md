# Requirements — ECART-4

## 1. Story summary
**Jira key:** [ECART-4](https://sasikanthreddy215.atlassian.net/browse/ECART-4)
**Title:** Remove an item from the cart
**Story:** As a shopper, I can remove an item I no longer want.

This requirements set matches the "Agreed requirements (Copilot Step 1)"
comment already posted on ECART-4 (2026-12-13), from an earlier run of
this story, reproduced here as the artifact of record rather than
superseded by a later, conflicting draft.

## 2. Scope
**In scope:** a dedicated trash/delete icon per cart line; a confirmation
dialog before removal; immediate cart line count/total update after
confirmed removal; empty-cart state when the last item is removed;
explicit error handling if removal fails.
**Out of scope:** an Undo action after removal; bulk/multi-select remove;
any change to add-to-cart or change-quantity behavior.

## 3. Functional requirements
- **FR-1:** The cart shall provide a trash/delete icon for each cart line item.
- **FR-2:** Selecting the trash/delete icon shall display a confirmation dialog before removal occurs.
- **FR-3:** Confirming removal shall remove the selected item from the cart.
- **FR-4:** Cancelling the confirmation dialog shall leave the selected item in the cart unchanged.
- **FR-5:** After successful confirmed removal, the cart line count and overall cart total shall update immediately.
- **FR-6:** If the last item is removed, the cart shall show an empty-cart state.
- **FR-7:** The system shall not offer an Undo action after item removal.
- **FR-8:** If removal fails due to a cart or network update failure, the system shall keep the item in the cart and display an error message.

## 4. Non-functional requirements
- **NFR-1:** Successful removal and cart total updates shall be reflected promptly after confirmation.
- **NFR-2:** A failed removal shall not corrupt or change other cart contents.
- **NFR-3:** The removal control and confirmation dialog shall remain usable across supported desktop and mobile viewport sizes.
- **NFR-4:** The confirmation dialog shall clearly identify the remove/cancel outcomes.

## 5. Acceptance criteria
- **AC-1:** Given an item in the cart, when the shopper selects the trash/delete icon, then a confirmation dialog is displayed and the item remains in the cart until removal is confirmed.
- **AC-2:** Given the confirmation dialog is open, when the shopper confirms removal, then the selected item is removed from the cart.
- **AC-3:** Given the confirmation dialog is open, when the shopper cancels, then the dialog closes and the selected item remains in the cart.
- **AC-4:** Given an item is removed successfully, when the removal completes, then the cart line count and overall total update immediately.
- **AC-5:** Given the shopper removes the last item in the cart, when the removal completes, then an empty-cart state is displayed.
- **AC-6:** Given an item is removed successfully, when the removal completes, then no Undo action is offered.
- **AC-7:** Given removal fails because the cart or network cannot be updated, when the failure occurs, then the item remains in the cart and an error message is displayed.

## 6. Business and validation rules
- Removal always requires explicit confirmation; there is no one-click, undo-protected removal path (this deliberately differs from ECART-3's quantity-to-0 soft-remove/undo behavior — the two features are not unified).
- A cancelled confirmation is a full no-op: no backend call, no state change.

## 7. Error scenarios and edge cases
- Backend/network failure during confirmed removal: the item stays in the cart (no optimistic removal before success), and an error message is shown (FR-8/AC-7).
- Double-confirming or confirming a line already removed by another tab/request: treated as not-found, not a new error.
- Removing an item that currently has a quantity-change (ECART-3 PATCH) in flight: the remove should still result in the line being gone, without corrupting other lines; exact handling is an implementation-level race case to confirm at Architecture/Design Review.

## 8. Dependencies and constraints
- Reuses `cart-service`'s existing cart/cart_item model, but needs a true, confirmed, non-undoable removal path — distinct from ECART-3's soft-remove-with-undo. Whether this is a new `DELETE /api/cart/items/{itemId}` endpoint (as speculatively listed in `docs/architecture-overview.md` §4 but not yet implemented) or reuses another mechanism is decided at Architecture (Stage 2).

## 9. Assumptions
- The confirmation dialog is a simple yes/no prompt (e.g. "Remove this item from your cart?"), not a complex form.
- "Error message" on failure (FR-8) follows the app's existing error-banner/toast pattern already used elsewhere in the cart UI.

## 10. Open questions
None remaining — this requirements set matches what was already agreed and posted to Jira on 2026-12-13.

## 11. Clarifications
- **Q: Does removal need a confirmation step?**
  A: Yes — a confirmation dialog, with explicit confirm/cancel outcomes (differs from ECART-2/ECART-3's "no confirmation" pattern).
- **Q: Should removal offer Undo?**
  A: No — explicitly no Undo action after removal (differs from ECART-3's quantity-to-0 undo).
- **Q: What happens if removal fails?**
  A: The item stays in the cart and an error message is shown.

## 12. Traceability
| FR/NFR | Acceptance criteria |
| --- | --- |
| FR-1, FR-2 | AC-1 |
| FR-3 | AC-2 |
| FR-4 | AC-3 |
| FR-5 | AC-4 |
| FR-6 | AC-5 |
| FR-7 | AC-6 |
| FR-8 | AC-7 |
| NFR-1 | AC-4 |
| NFR-2 | AC-7 |
| NFR-3, NFR-4 | AC-1 (implicit) |

## 13. Approval status
Approved on 2026-12-14 (matching the pre-existing Jira-agreed requirements from 2026-12-13).
