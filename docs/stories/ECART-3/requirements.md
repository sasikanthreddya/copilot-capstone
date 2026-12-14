# Requirements

## 1. Story summary

**Jira key:** [ECART-3](https://sasikanthreddy215.atlassian.net/jira/browse/ECART-3)

**Epic:** ECART-1 - Shopping Cart

**Story:** As a shopper, I can change the quantity of an item and see the total update right away.

## 2. Functional requirements

- **FR-1:** The shopper can change an item's quantity in the cart using either a +/- stepper control or a numeric input field.
- **FR-2:** Reducing an item's quantity to 0 shall remove that line item from the cart.
- **FR-3:** The system shall prevent an item's cart quantity from exceeding the product's remaining in-stock quantity.
- **FR-4:** When a quantity change would exceed the available inventory, the system shall clamp the quantity to the current stock limit and display a clear message containing the remaining stock count.
- **FR-5:** A quantity change shall take effect immediately, without requiring a separate confirm/update action.
- **FR-6:** After a quantity change, the cart's line total (for that item) and overall cart total shall update immediately to reflect the new quantity.
- **FR-7:** A typed numeric quantity shall be validated against the stock limit on every keystroke, not only once the field loses focus.
- **FR-8:** Stock is the only upper bound on an item's cart quantity; there is no separate fixed/flat quantity cap.
- **FR-9:** When a quantity-to-0 change auto-removes an item, the shopper shall be offered an undo option to restore that line item.
- **FR-10:** If an item becomes unavailable (stock depleted) during a quantity update, the system shall show an out-of-stock indicator for that item and suggest similar products from the same category (e.g. another toy car for an out-of-stock toy car).
- **FR-11:** The undo option offered after an auto-remove (FR-9) shall remain available for 1 hour, after which the removal becomes permanent.

## 3. Non-functional requirements

- **NFR-1:** Quantity and total updates shall be reflected to the shopper promptly after the triggering action (stepper click, typed value, or item removal via zero quantity).
- **NFR-2:** Inventory and cart state shall remain consistent across quantity changes and other cart/product-page actions.
- **NFR-3:** Quantity-change and stock-limit failures shall be handled without corrupting existing cart contents.
- **NFR-4:** The quantity controls, totals, and any stock-limit message shall remain usable across supported desktop and mobile viewport sizes.

## 4. Acceptance criteria

- **AC-1:** Given an item in the cart with available stock remaining, when the shopper increases its quantity via the stepper or the numeric field, then the quantity and the cart total update immediately.
- **AC-2:** Given an item in the cart, when the shopper decreases its quantity to 0, then the item is removed from the cart and the cart total updates accordingly.
- **AC-3:** Given an item with N units remaining in stock, when the shopper's requested quantity would exceed N, then the quantity is clamped to N and a message stating the remaining stock count is shown.
- **AC-4:** Given a quantity change within the available stock limit, when the change is made, then no confirmation step is required for the new quantity and total to apply.
- **AC-5:** Given a quantity-change attempt that fails (e.g. stock limit reached), when the failure occurs, then the rest of the cart's contents remain unchanged.
- **AC-6:** Given the shopper is typing a quantity into the numeric field, when each keystroke is entered, then the value is validated against the stock limit immediately, without waiting for blur.
- **AC-7:** Given an item is auto-removed after its quantity is set to 0, when the removal happens, then the shopper is shown an undo option that restores the item and its prior quantity.
- **AC-8:** Given an item's stock is depleted by another process while the shopper is adjusting its quantity, when the update is attempted, then the item is shown as out of stock and similar products from the same category are suggested.
- **AC-9:** Given an item was auto-removed via quantity-to-0, when the shopper chooses undo within 1 hour, then the item and its prior quantity are restored; after 1 hour, undo is no longer available.

## 5. Assumptions

- Both a +/- stepper and a direct numeric input are available for setting quantity, consistent with common cart UI patterns.
- Inventory availability is calculated against the current remaining stock for the product, consistent with ECART-2.
- The clamp-and-message behavior for exceeding stock mirrors the pattern already agreed for add-to-cart in ECART-2 (FR-5/AC-4).
- "Right away" / "immediately" means no explicit confirm/update button is needed; the change applies on stepper click or on every keystroke in the numeric field.
- An undo action restores both the removed item and its prior quantity, rather than re-adding it at quantity 1.
- "Suggested items" means the system shows similar products from the same category as the out-of-stock item (e.g. a toy car out of stock suggests another toy car, not an unrelated product).

## 6. Open questions

- None remaining.

## 7. Clarifications

- **Q: How does the shopper change quantity in the cart — what UI control is used?**
  A: Both — a numeric field flanked by +/- buttons.
- **Q: What should happen when the shopper reduces an item's quantity to 0?**
  A: Auto-remove the item from the cart.
- **Q: What is the upper bound on quantity for an item in the cart?**
  A: The current stock limit (same rule as ECART-2).
- **Q: When does the quantity change take effect — immediately, or only after an explicit action?**
  A: Immediately.
- **Q: If the shopper tries to type/increment past the stock limit, what should happen?**
  A: Clamp to the stock limit and show a message with the remaining stock count (same pattern as ECART-2 AC-4).
- **Q: Should typed numeric input apply on every keystroke, or only once the field loses focus?**
  A: Every keystroke.
- **Q: Is there a maximum quantity cap independent of stock, or is stock the only bound?**
  A: Stock is the only bound.
- **Q: Should removing the last item via quantity-to-0 show any additional confirmation or undo option?**
  A: Yes, an undo option.
- **Q: How should concurrent stock changes be reconciled at the moment of the update?**
  A: Show the item as out of stock and suggest alternative items.
- **Q: What is the undo window/duration before the removal becomes permanent?**
  A: 1 hour.
- **Q: What criteria determine which "suggested items" are shown alongside an out-of-stock notice?**
  A: Similar products from the same category (e.g. an out-of-stock toy car suggests another toy car, like a toy bike).
