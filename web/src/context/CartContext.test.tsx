import { describe, expect, it, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { CartProvider, useCart } from './CartContext';
import * as cartApi from '../api/cartApi';

function Harness({ productId }: { productId: string }) {
  const { cart, addItem, changeQuantity, restoreItem, removeItem, quantityInCart } = useCart();
  return (
    <div>
      <span data-testid="item-count">{cart?.itemCount ?? 0}</span>
      <span data-testid="quantity-in-cart">{quantityInCart(productId)}</span>
      <button onClick={() => addItem(productId)}>add</button>
      <button onClick={() => changeQuantity('i1', 3)}>change</button>
      <button onClick={() => restoreItem('i1')}>restore</button>
      <button onClick={() => removeItem('i1')}>remove</button>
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

  it('changeQuantity replaces state with the response (ECART-3 T10)', async () => {
    vi.spyOn(cartApi, 'getCart').mockResolvedValue({
      cartId: 'c1',
      items: [],
      itemCount: 0,
      total: 0,
      currency: 'USD',
      updatedAt: '',
    });
    vi.spyOn(cartApi, 'changeQuantity').mockResolvedValue({
      cartId: 'c1',
      items: [{ itemId: 'i1', productId: 'p1', name: 'Toy car', unitPrice: 9.99, quantity: 3, lineTotal: 29.97, availableQuantity: 5 }],
      itemCount: 3,
      total: 29.97,
      currency: 'USD',
      updatedAt: '',
    });

    render(
      <CartProvider>
        <Harness productId="p1" />
      </CartProvider>,
    );

    await userEvent.click(screen.getByText('change'));

    await waitFor(() => expect(screen.getByTestId('item-count')).toHaveTextContent('3'));
  });

  it('restoreItem replaces state with the response (ECART-3 T10)', async () => {
    vi.spyOn(cartApi, 'getCart').mockResolvedValue({
      cartId: 'c1',
      items: [],
      itemCount: 0,
      total: 0,
      currency: 'USD',
      updatedAt: '',
      removedItems: [{ itemId: 'i1', productId: 'p1', name: 'Toy car', quantity: 1, undoExpiresAt: '2026-01-01T13:00:00Z' }],
    });
    vi.spyOn(cartApi, 'restoreCartItem').mockResolvedValue({
      cartId: 'c1',
      items: [{ itemId: 'i1', productId: 'p1', name: 'Toy car', unitPrice: 9.99, quantity: 1, lineTotal: 9.99, availableQuantity: 5 }],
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

    await userEvent.click(screen.getByText('restore'));

    await waitFor(() => expect(screen.getByTestId('item-count')).toHaveTextContent('1'));
  });

  it('removeItem replaces state with the response (ECART-4 T5)', async () => {
    vi.spyOn(cartApi, 'getCart').mockResolvedValue({
      cartId: 'c1',
      items: [{ itemId: 'i1', productId: 'p1', name: 'Toy car', unitPrice: 9.99, quantity: 1, lineTotal: 9.99, availableQuantity: 5 }],
      itemCount: 1,
      total: 9.99,
      currency: 'USD',
      updatedAt: '',
    });
    vi.spyOn(cartApi, 'removeItem').mockResolvedValue({
      cartId: 'c1',
      items: [],
      itemCount: 0,
      total: 0,
      currency: 'USD',
      updatedAt: '',
    });

    render(
      <CartProvider>
        <Harness productId="p1" />
      </CartProvider>,
    );

    await waitFor(() => expect(screen.getByTestId('item-count')).toHaveTextContent('1'));
    await userEvent.click(screen.getByText('remove'));

    await waitFor(() => expect(screen.getByTestId('item-count')).toHaveTextContent('0'));
  });
});
