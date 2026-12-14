import { createContext, ReactNode, useCallback, useContext, useEffect, useState } from 'react';
import * as cartApi from '../api/cartApi';
import { CartResponse } from '../api/types';

interface CartContextValue {
  cart: CartResponse | null;
  loading: boolean;
  /** ECART-2 T6: calls POST /api/cart/items, replaces state with the response, and returns it. */
  addItem: (productId: string) => Promise<CartResponse>;
  /** Cart quantity already held for a product, or 0 if it isn't in the cart (used to disable Add to Cart at the stock limit - AC-3). */
  quantityInCart: (productId: string) => number;
}

const CartContext = createContext<CartContextValue | undefined>(undefined);

export function CartProvider({ children }: { children: ReactNode }) {
  const [cart, setCart] = useState<CartResponse | null>(null);
  const [loading, setLoading] = useState(true);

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

  const quantityInCart = useCallback(
    (productId: string) => cart?.items.find((item) => item.productId === productId)?.quantity ?? 0,
    [cart],
  );

  return (
    <CartContext.Provider value={{ cart, loading, addItem, quantityInCart }}>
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
