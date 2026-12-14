# Requirements

## 1. Story summary

**Jira key:** [ECART-4](https://sasikanthreddy215.atlassian.net/browse/ECART-4)

**Epic:** ECART-1 - Shopping Cart

**Story:** As a shopper, I can remove an item I no longer want.

## 2. Functional requirements

- **FR-1:** The cart shall provide a trash/delete icon for each cart line item.
- **FR-2:** Selecting the trash/delete icon shall display a confirmation dialog before removal occurs.
- **FR-3:** Confirming removal shall remove the selected item from the cart.
- **FR-4:** Cancelling the confirmation dialog shall leave the selected item in the cart unchanged.
- **FR-5:** After a successful confirmed removal, the cart line count and overall cart total shall update immediately.
- **FR-6:** If the last item is removed, the cart shall show an empty-cart state.
- **FR-7:** The system shall not offer an Undo action after item removal.
- **FR-8:** If removal fails due to a cart or network update failure, the system shall keep the item in the cart and display an error message.

## 3. Non-functional requirements

- **NFR-1:** Successful removal and cart total updates shall be reflected promptly after confirmation.
- **NFR-2:** A failed removal shall not corrupt or change other cart contents.
- **NFR-3:** The removal control and confirmation dialog shall remain usable across supported desktop and mobile viewport sizes.
- **NFR-4:** The confirmation dialog shall clearly identify the remove/cancel outcomes.

## 4. Acceptance criteria

- **AC-1:** Given an item in the cart, when the shopper selects the trash/delete icon, then a confirmation dialog is displayed and the item remains in the cart until removal is confirmed.
- **AC-2:** Given the confirmation dialog is open, when the shopper confirms removal, then the selected item is removed from the cart.
- **AC-3:** Given the confirmation dialog is open, when the shopper cancels, then the dialog closes and the selected item remains in the cart.
- **AC-4:** Given an item is removed successfully, when the removal completes, then the cart line count and overall total update immediately.
- **AC-5:** Given the shopper removes the last item in the cart, when the removal completes, then an empty-cart state is displayed.
- **AC-6:** Given an item is removed successfully, when the removal completes, then no Undo action is offered.
- **AC-7:** Given removal fails because the cart or network cannot be updated, when the failure occurs, then the item remains in the cart and an error message is displayed.

## 5. Assumptions

- "Trash/delete icon" means the visual control used to initiate removal for each cart line item.
- Confirmation dialog actions provide explicit confirmation and cancellation choices.
- "Immediately" means no page refresh or separate save action is required after removal confirmation.
- The cart total excludes the removed item and remains consistent with the remaining cart contents.

## 6. Open questions

- None remaining.

## 7. Clarifications

- **Q: How should the shopper initiate removal from the cart?**
  A: A trash/delete icon.
- **Q: Should removing an item require confirmation before it is removed, or should it remove immediately?**
  A: Show a confirmation dialog.
- **Q: After the shopper confirms removal, should the item be available through an Undo action?**
  A: No undo action.
- **Q: When an item is removed, how should the cart total and empty-cart state behave?**
  A: Update the line count and total immediately; show an empty-cart state if no items remain.
- **Q: If removal fails, should the item remain in place and show an error message?**
  A: Yes, keep the item and show an error.
