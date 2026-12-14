import { createContext, ReactNode, useCallback, useContext, useEffect, useRef, useState } from 'react';
import * as cartApi from '../api/cartApi';
import { CartResponse } from '../api/types';

interface CartContextValue {
  cart: CartResponse | null;
  loading: boolean;
  /** ECART-2 T6: calls POST /api/cart/items, replaces state with the response, and returns it. */
  addItem: (productId: string) => Promise<CartResponse>;
  /**
   * ECART-3 T10: calls PATCH /api/cart/items/{itemId}. Tracks a per-item
   * request sequence (design-review Finding 2) so that if a newer change
   * for the same item has since been issued, a stale response is not
   * applied and `null` is returned instead.
   */
  changeQuantity: (itemId: string, quantity: number) => Promise<CartResponse | null>;
  /** ECART-3 T10: calls POST /api/cart/items/{itemId}/restore. */
  restoreItem: (itemId: string) => Promise<CartResponse>;
  /**
   * ECART-4 T5: calls DELETE /api/cart/items/{itemId}. On success, replaces
   * cart state and returns the response. On failure, the error propagates
   * and cart state is left untouched (FR-8, NFR-2).
   */
  removeItem: (itemId: string) => Promise<CartResponse>;
  /** Cart quantity already held for a product, or 0 if it isn't in the cart (used to disable Add to Cart at the stock limit - AC-3). */
  quantityInCart: (productId: string) => number;
}

const CartContext = createContext<CartContextValue | undefined>(undefined);

export function CartProvider({ children }: { children: ReactNode }) {
  const [cart, setCart] = useState<CartResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const changeSeqRef = useRef<Record<string, number>>({});

  useEffect(() => {
    let cancelled = false;
    cartApi
      .getCart()
      .then((response) => {
        if (!cancelled) setCart(response);
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, []);

  const addItem = useCallback(async (productId: string) => {
    const response = await cartApi.addItem(productId);
    setCart(response);
    return response;
  }, []);

  const changeQuantity = useCallback(async (itemId: string, quantity: number) => {
    const seq = (changeSeqRef.current[itemId] ?? 0) + 1;
    changeSeqRef.current[itemId] = seq;

    const response = await cartApi.changeQuantity(itemId, quantity);

    if (changeSeqRef.current[itemId] !== seq) {
      // A newer change for this item was issued while this one was in
      // flight; discard this now-stale response (design-review Finding 2).
      return null;
    }
    setCart(response);
    return response;
  }, []);

  const restoreItem = useCallback(async (itemId: string) => {
    const response = await cartApi.restoreCartItem(itemId);
    setCart(response);
    return response;
  }, []);

  const removeItem = useCallback(async (itemId: string) => {
    const response = await cartApi.removeItem(itemId);
    setCart(response);
    return response;
  }, []);

  const quantityInCart = useCallback(
    (productId: string) => cart?.items.find((item) => item.productId === productId)?.quantity ?? 0,
    [cart],
  );

  return (
    <CartContext.Provider
      value={{ cart, loading, addItem, changeQuantity, restoreItem, removeItem, quantityInCart }}
    >
      {children}
    </CartContext.Provider>
  );
}

export function useCart(): CartContextValue {
  const context = useContext(CartContext);
  if (!context) {
    throw new Error('useCart must be used within a CartProvider');
  }
  return context;
}
