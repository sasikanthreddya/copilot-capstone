import { useCart } from '../context/CartContext';

/** ECART-2 T8: re-renders from CartContext.cart.itemCount after addItem - no new wiring needed. */
export function HeaderCartBadge() {
  const { cart } = useCart();
  const itemCount = cart?.itemCount ?? 0;

  return (
    <span aria-label="cart item count" data-testid="header-cart-badge">
      {itemCount}
    </span>
  );
}
