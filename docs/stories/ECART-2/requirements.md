# Requirements

## 1. Story summary

**Jira key:** ECART-2

**Epic:** ECART-1 - Shopping Cart

**Story:** As a shopper, I can add a product from the product page to my cart so I can buy it later.

## 2. Functional requirements

- **FR-1:** The shopper can add an in-stock product to the cart from the product page.
- **FR-2:** When the product is not already in the cart, the system shall add quantity 1.
- **FR-3:** When the shopper adds a product that is already in the cart, the system shall increase its cart quantity by 1.
- **FR-4:** The system shall prevent the cart quantity from exceeding the product's remaining in-stock quantity.
- **FR-5:** When adding would exceed the available inventory, the system shall keep the quantity at the current stock limit and display a clear message containing the remaining stock count.
- **FR-6:** The cart contents shall remain the same after sign-out and browser closure.
- **FR-7:** After a successful add operation, the product page shall display an on-screen confirmation and update the cart item count.

## 3. Non-functional requirements

- **NFR-1:** The add-to-cart operation shall provide confirmation feedback promptly after successful completion.
- **NFR-2:** Inventory and cart state shall remain consistent across product-page actions and cart views.
- **NFR-3:** Cart persistence shall preserve the shopper's cart contents across sessions and browser restarts.
- **NFR-4:** The add-to-cart state and confirmation shall remain usable across supported desktop and mobile viewport sizes.
- **NFR-5:** Add-to-cart and stock-limit failures shall be handled without corrupting existing cart contents.

## 4. Acceptance criteria

- **AC-1:** Given an in-stock product not in the cart, when the shopper selects Add to Cart, then quantity 1 is added and the cart count increases by 1.
- **AC-2:** Given a product already in the cart, when the shopper adds it again from the product page, then the cart quantity increases by 1 and no duplicate line item is created.
- **AC-3:** Given a product with N units remaining, when the cart quantity reaches N, then the system does not permit further quantity increases.
- **AC-4:** Given a shopper attempting to add past the available stock limit, when the request is submitted, then the cart remains at the stock limit and a message indicating the remaining stock count is shown.
- **AC-5:** Given cart contents saved for a shopper, when the shopper signs out, closes the browser, and returns, then the same cart contents remain available.
- **AC-6:** Given a successful add operation, when the cart is updated, then the product page shows an on-screen confirmation and the cart count reflects the updated quantity.

## 5. Assumptions

- The product page does not provide a quantity selector; each Add to Cart action adds exactly one unit.
- An out-of-stock product cannot be added to the cart.
- The cart count represents the total quantity of products in the cart rather than the number of line items.
- Inventory availability is calculated against the current remaining stock for the product.
- "Remain the same" across sign-out and browser closure refers to cart data being retained by the existing shopper session or account-backed cart.

## 6. Open questions

- None remaining.

## 7. Clarifications

- **Q: Which authentication state is required for account-backed cart persistence?**
  A: Signed-in shoppers only. Guest carts persist via the existing guest-cart
  token/localStorage mechanism, not indefinitely.
- **Q: How are inventory changes between product-page visits and cart additions reconciled?**
  A: CartService checks stock live, at the moment of the add call, not a
  value cached on the product page.
- **Q: What exact wording and duration should the on-screen confirmation use?**
  A: An "Added to cart" toast/banner, auto-dismissing after about 3 seconds.
- **Q: Should cart persistence merge an anonymous cart with a signed-in shopper's existing cart?**
  A: Yes — this story reuses the existing merge-on-sign-in rule (quantities
  added, capped at stock, guest cart deleted); it does not define new merge
  behavior.
