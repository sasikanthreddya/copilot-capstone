import { describe, expect, it, vi, beforeEach } from 'vitest';
import { render, screen, waitFor, fireEvent } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { CartProvider } from '../context/CartContext';
import { CartPage } from './CartPage';
import * as cartApi from '../api/cartApi';
import { ApiError, CartResponse } from '../api/types';

function cartWithQuantity(quantity: number): CartResponse {
  return {
    cartId: 'c1',
    items: [
      {
        itemId: 'i1',
        productId: 'p1',
        name: 'Toy car',
        unitPrice: 9.99,
        quantity,
        lineTotal: 9.99 * quantity,
        availableQuantity: 5,
      },
    ],
    itemCount: quantity,
    total: 9.99 * quantity,
    currency: 'USD',
    updatedAt: '',
    removedItems: [],
    outOfStockItems: [],
  };
}

function renderCartPage() {
  return render(
    <CartProvider>
      <CartPage />
    </CartProvider>,
  );
}

describe('CartPage', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  it('updates quantity and total immediately on increase (AC-1)', async () => {
    vi.spyOn(cartApi, 'getCart').mockResolvedValue(cartWithQuantity(1));
    vi.spyOn(cartApi, 'changeQuantity').mockResolvedValue(cartWithQuantity(2));

    renderCartPage();
    await userEvent.click(await screen.findByLabelText('Increase quantity of Toy car'));

    await waitFor(() => expect(screen.getByText('Total: 19.98')).toBeInTheDocument());
  });

  it('setting quantity to 0 removes the line and offers undo (AC-7, FR-9)', async () => {
    vi.spyOn(cartApi, 'getCart').mockResolvedValue(cartWithQuantity(1));
    vi.spyOn(cartApi, 'changeQuantity').mockResolvedValue({
      ...cartWithQuantity(0),
      items: [],
      removedItems: [
        { itemId: 'i1', productId: 'p1', name: 'Toy car', quantity: 1, undoExpiresAt: '2026-01-01T13:00:00Z' },
      ],
    });

    renderCartPage();
    await userEvent.click(await screen.findByLabelText('Decrease quantity of Toy car'));

    expect(await screen.findByText('Toy car removed from cart.')).toBeInTheDocument();
    expect(screen.getByText('Undo')).toBeInTheDocument();
  });

  it('shows the clamp message at the stock limit (AC-3/AC-4)', async () => {
    vi.spyOn(cartApi, 'getCart').mockResolvedValue(cartWithQuantity(1));
    vi.spyOn(cartApi, 'changeQuantity').mockResolvedValue({
      ...cartWithQuantity(5),
      items: [
        {
          itemId: 'i1',
          productId: 'p1',
          name: 'Toy car',
          unitPrice: 9.99,
          quantity: 5,
          lineTotal: 49.95,
          availableQuantity: 5,
          message: 'Only 5 left in stock.',
        },
      ],
    });

    renderCartPage();
    fireEvent.change(await screen.findByLabelText('Quantity of Toy car'), { target: { value: '9' } });

    expect(await screen.findByText('Only 5 left in stock.')).toBeInTheDocument();
  });

  it('discards a stale response when a newer change was issued first (design-review Finding 2)', async () => {
    vi.spyOn(cartApi, 'getCart').mockResolvedValue(cartWithQuantity(1));

    let resolveFirst!: (value: CartResponse) => void;
    let resolveSecond!: (value: CartResponse) => void;
    const firstResponse = new Promise<CartResponse>((resolve) => {
      resolveFirst = resolve;
    });
    const secondResponse = new Promise<CartResponse>((resolve) => {
      resolveSecond = resolve;
    });

    const changeQuantitySpy = vi.spyOn(cartApi, 'changeQuantity');
    changeQuantitySpy.mockImplementationOnce(() => firstResponse);
    changeQuantitySpy.mockImplementationOnce(() => secondResponse);

    renderCartPage();
    const input = await screen.findByLabelText('Quantity of Toy car');

    fireEvent.change(input, { target: { value: '2' } });
    fireEvent.change(input, { target: { value: '5' } });

    // The newer (second) request resolves first with quantity 5.
    resolveSecond(cartWithQuantity(5));
    await waitFor(() => expect(screen.getByLabelText('Quantity of Toy car')).toHaveValue(5));

    // The stale (first) request resolves afterwards with quantity 2; it must not overwrite.
    resolveFirst(cartWithQuantity(2));
    await new Promise((resolve) => setTimeout(resolve, 0));
    expect(screen.getByLabelText('Quantity of Toy car')).toHaveValue(5);
  });

  it('restores a removed item via undo', async () => {
    vi.spyOn(cartApi, 'getCart').mockResolvedValue({
      ...cartWithQuantity(0),
      items: [],
      removedItems: [
        { itemId: 'i1', productId: 'p1', name: 'Toy car', quantity: 1, undoExpiresAt: '2026-01-01T13:00:00Z' },
      ],
    });
    vi.spyOn(cartApi, 'restoreCartItem').mockResolvedValue(cartWithQuantity(1));

    renderCartPage();
    await userEvent.click(await screen.findByText('Undo'));

    await waitFor(() => expect(screen.getByText('Total: 9.99')).toBeInTheDocument());
  });

  it('shows an out-of-stock indicator with suggested products (AC-8)', async () => {
    vi.spyOn(cartApi, 'getCart').mockResolvedValue({
      ...cartWithQuantity(0),
      items: [],
      outOfStockItems: [
        {
          itemId: 'i1',
          productId: 'p1',
          name: 'Toy car',
          availableQuantity: 0,
          message: 'This item just went out of stock.',
          suggestedProducts: [{ productId: 'p2', name: 'Toy bike', unitPrice: 12.5 }],
        },
      ],
    });

    renderCartPage();

    expect(await screen.findByText(/This item just went out of stock\./)).toBeInTheDocument();
    expect(screen.getByText('Toy bike - 12.50')).toBeInTheDocument();
  });

  it('confirming remove deletes the line and updates the total (AC-1, AC-2, AC-4)', async () => {
    vi.spyOn(cartApi, 'getCart').mockResolvedValue(cartWithQuantity(2));
    vi.spyOn(cartApi, 'removeItem').mockResolvedValue({ ...cartWithQuantity(0), items: [] });

    renderCartPage();
    await userEvent.click(await screen.findByLabelText('Remove Toy car'));
    expect(screen.getByText('Remove this item from your cart?')).toBeInTheDocument();

    await userEvent.click(screen.getByLabelText('Confirm remove Toy car'));

    await waitFor(() => expect(screen.getByText('Total: 0.00')).toBeInTheDocument());
    expect(screen.queryByTestId('cart-line-i1')).not.toBeInTheDocument();
  });

  it('cancelling remove leaves the item in the cart unchanged (AC-3)', async () => {
    vi.spyOn(cartApi, 'getCart').mockResolvedValue(cartWithQuantity(2));
    const removeSpy = vi.spyOn(cartApi, 'removeItem');

    renderCartPage();
    await userEvent.click(await screen.findByLabelText('Remove Toy car'));
    await userEvent.click(screen.getByLabelText('Cancel remove Toy car'));

    expect(screen.queryByText('Remove this item from your cart?')).not.toBeInTheDocument();
    expect(screen.getByTestId('cart-line-i1')).toBeInTheDocument();
    expect(removeSpy).not.toHaveBeenCalled();
  });

  it('removing the only item shows the empty-cart state (AC-5)', async () => {
    vi.spyOn(cartApi, 'getCart').mockResolvedValue(cartWithQuantity(1));
    vi.spyOn(cartApi, 'removeItem').mockResolvedValue({ ...cartWithQuantity(0), items: [] });

    renderCartPage();
    await userEvent.click(await screen.findByLabelText('Remove Toy car'));
    await userEvent.click(screen.getByLabelText('Confirm remove Toy car'));

    expect(await screen.findByText('Your cart is empty.')).toBeInTheDocument();
  });

  it('a removal never offers undo (AC-6)', async () => {
    vi.spyOn(cartApi, 'getCart').mockResolvedValue(cartWithQuantity(1));
    vi.spyOn(cartApi, 'removeItem').mockResolvedValue({ ...cartWithQuantity(0), items: [] });

    renderCartPage();
    await userEvent.click(await screen.findByLabelText('Remove Toy car'));
    await userEvent.click(screen.getByLabelText('Confirm remove Toy car'));

    await waitFor(() => expect(screen.getByText('Your cart is empty.')).toBeInTheDocument());
    expect(screen.queryByText('Undo')).not.toBeInTheDocument();
  });

  it('a failed removal keeps the item and shows an error message (AC-7)', async () => {
    vi.spyOn(cartApi, 'getCart').mockResolvedValue(cartWithQuantity(2));
    vi.spyOn(cartApi, 'removeItem').mockRejectedValue(
      new ApiError(500, { code: 'INTERNAL_ERROR', message: 'Could not update the cart.', correlationId: 'c1' }),
    );

    renderCartPage();
    await userEvent.click(await screen.findByLabelText('Remove Toy car'));
    await userEvent.click(screen.getByLabelText('Confirm remove Toy car'));

    expect(await screen.findByText('Could not update the cart.')).toBeInTheDocument();
    expect(screen.getByTestId('cart-line-i1')).toBeInTheDocument();
  });
});
