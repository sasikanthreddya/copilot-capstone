import { useState } from 'react';
import { useCart } from '../context/CartContext';
import { Notifications, useNotifications } from '../components/Notifications';
import { ApiError } from '../api/types';

/** ECART-3 T11, ECART-4 T6. */
export function CartPage() {
  const { cart, changeQuantity, restoreItem, removeItem } = useCart();
  const { notifications, notify } = useNotifications();
  const [confirmingItemId, setConfirmingItemId] = useState<string | null>(null);

  async function handleChange(itemId: string, quantity: number) {
    const response = await changeQuantity(itemId, Math.max(0, quantity));
    if (!response) {
      return; // stale response for this item; a newer change already applied (Finding 2)
    }
    const line = response.items.find((item) => item.itemId === itemId);
    if (line?.message) {
      notify('info', line.message);
    }
    const outOfStock = (response.outOfStockItems ?? []).find((item) => item.itemId === itemId);
    if (outOfStock) {
      notify('info', outOfStock.message);
    }
  }

  async function handleRestore(itemId: string) {
    await restoreItem(itemId);
  }

  function handleRemoveClick(itemId: string) {
    setConfirmingItemId(itemId);
  }

  function handleCancelRemove() {
    setConfirmingItemId(null);
  }

  /** ECART-4 FR-3,FR-8: confirmed removal; on failure the item stays and an error is shown. */
  async function handleConfirmRemove(itemId: string) {
    try {
      await removeItem(itemId);
    } catch (error) {
      const message = error instanceof ApiError ? error.message : 'Could not remove this item. Please try again.';
      notify('error', message);
    } finally {
      setConfirmingItemId(null);
    }
  }

  if (!cart) {
    return null;
  }

  return (
    <div className="cart-page">
      <Notifications notifications={notifications} />
      <h1>Cart</h1>

      {cart.items.length === 0 && <p role="status">Your cart is empty.</p>}

      <ul>
        {cart.items.map((item) => (
          <li key={item.itemId} data-testid={`cart-line-${item.itemId}`}>
            <span>{item.name}</span>
            <button type="button" aria-label={`Decrease quantity of ${item.name}`}
                    onClick={() => handleChange(item.itemId, item.quantity - 1)}>
              -
            </button>
            <input
              type="number"
              min={0}
              aria-label={`Quantity of ${item.name}`}
              value={item.quantity}
              onChange={(event) => {
                const parsed = Number.parseInt(event.target.value, 10);
                if (!Number.isNaN(parsed)) {
                  handleChange(item.itemId, parsed);
                }
              }}
            />
            <button type="button" aria-label={`Increase quantity of ${item.name}`}
                    onClick={() => handleChange(item.itemId, item.quantity + 1)}>
              +
            </button>
            <span>{item.lineTotal.toFixed(2)}</span>

            {confirmingItemId === item.itemId ? (
              <span data-testid={`confirm-remove-${item.itemId}`}>
                Remove this item from your cart?{' '}
                <button type="button" aria-label={`Confirm remove ${item.name}`}
                        onClick={() => handleConfirmRemove(item.itemId)}>
                  Remove
                </button>
                <button type="button" aria-label={`Cancel remove ${item.name}`}
                        onClick={handleCancelRemove}>
                  Cancel
                </button>
              </span>
            ) : (
              <button type="button" aria-label={`Remove ${item.name}`}
                      onClick={() => handleRemoveClick(item.itemId)}>
                🗑
              </button>
            )}
          </li>
        ))}
      </ul>

      <p>Total: {cart.total.toFixed(2)}</p>

      {(cart.removedItems ?? []).map((removed) => (
        <div key={removed.itemId} role="status" data-testid={`undo-${removed.itemId}`}>
          {removed.name} removed from cart.{' '}
          <button type="button" onClick={() => handleRestore(removed.itemId)}>
            Undo
          </button>
        </div>
      ))}

      {(cart.outOfStockItems ?? []).map((outOfStock) => (
        <div key={outOfStock.itemId} role="status" data-testid={`out-of-stock-${outOfStock.itemId}`}>
          <p>
            {outOfStock.name}: {outOfStock.message}
          </p>
          {outOfStock.suggestedProducts.length > 0 && (
            <ul>
              {outOfStock.suggestedProducts.map((suggestion) => (
                <li key={suggestion.productId}>
                  {suggestion.name} - {suggestion.unitPrice.toFixed(2)}
                </li>
              ))}
            </ul>
          )}
        </div>
      ))}
    </div>
  );
}
