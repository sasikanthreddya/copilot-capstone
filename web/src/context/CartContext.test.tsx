import { describe, expect, it, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { CartProvider, useCart } from './CartContext';
import * as cartApi from '../api/cartApi';

function Harness({ productId }: { productId: string }) {
  const { cart, addItem, quantityInCart } = useCart();
  return (
    <div>
      <span data-testid="item-count">{cart?.itemCount ?? 0}</span>
      <span data-testid="quantity-in-cart">{quantityInCart(productId)}</span>
      <button onClick={() => addItem(productId)}>add</button>
    </div>
  );
}

describe('CartContext', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  it('loads the initial cart and replaces state after addItem', async () => {
    vi.spyOn(cartApi, 'getCart').mockResolvedValue({
      cartId: 'c1',
      items: [],
      itemCount: 0,
      total: 0,
      currency: 'USD',
      updatedAt: '',
    });
    vi.spyOn(cartApi, 'addItem').mockResolvedValue({
      cartId: 'c1',
      items: [
        { itemId: 'i1', productId: 'p1', name: 'Toy car', unitPrice: 9.99, quantity: 1, lineTotal: 9.99, availableQuantity: 5 },
      ],
      itemCount: 1,
      total: 9.99,
      currency: 'USD',
      updatedAt: '',
    });

    render(
      <CartProvider>
        <Harness productId="p1" />
      </CartProvider>,
    );

    await waitFor(() => expect(screen.getByTestId('quantity-in-cart')).toHaveTextContent('0'));

    await userEvent.click(screen.getByText('add'));

    await waitFor(() => expect(screen.getByTestId('item-count')).toHaveTextContent('1'));
    expect(screen.getByTestId('quantity-in-cart')).toHaveTextContent('1');
  });
});
