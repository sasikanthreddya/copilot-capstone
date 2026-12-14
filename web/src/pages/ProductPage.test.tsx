import { describe, expect, it, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { CartProvider } from '../context/CartContext';
import { ProductPage, Product } from './ProductPage';
import * as cartApi from '../api/cartApi';
import { ApiError } from '../api/types';

const product: Product = {
  productId: 'p1',
  name: 'Toy car',
  unitPrice: 9.99,
  availableQuantity: 5,
};

function renderProductPage(p: Product = product) {
  return render(
    <CartProvider>
      <ProductPage product={p} />
    </CartProvider>,
  );
}

describe('ProductPage', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
    vi.spyOn(cartApi, 'getCart').mockResolvedValue({
      cartId: 'c1',
      items: [],
      itemCount: 0,
      total: 0,
      currency: 'USD',
      updatedAt: '',
    });
  });

  it('shows confirmation on a successful add (AC-6)', async () => {
    vi.spyOn(cartApi, 'addItem').mockResolvedValue({
      cartId: 'c1',
      items: [{ itemId: 'i1', productId: 'p1', name: 'Toy car', unitPrice: 9.99, quantity: 1, lineTotal: 9.99, availableQuantity: 5 }],
      itemCount: 1,
      total: 9.99,
      currency: 'USD',
      updatedAt: '',
    });

    renderProductPage();
    await userEvent.click(await screen.findByText('Add to Cart'));

    expect(await screen.findByText('Added to cart')).toBeInTheDocument();
  });

  it('shows the stock-limit message when the response clamps the item (AC-4)', async () => {
    vi.spyOn(cartApi, 'addItem').mockResolvedValue({
      cartId: 'c1',
      items: [{ itemId: 'i1', productId: 'p1', name: 'Toy car', unitPrice: 9.99, quantity: 5, lineTotal: 49.95, availableQuantity: 5, message: 'Only 5 left in stock.' }],
      itemCount: 5,
      total: 49.95,
      currency: 'USD',
      updatedAt: '',
    });

    renderProductPage();
    await userEvent.click(await screen.findByText('Add to Cart'));

    expect(await screen.findByText('Only 5 left in stock.')).toBeInTheDocument();
  });

  it('disables Add to Cart when the product is out of stock', async () => {
    renderProductPage({ ...product, availableQuantity: 0 });

    await waitFor(() => expect(screen.getByText('Add to Cart')).toBeDisabled());
    expect(screen.getByText('Out of stock')).toBeInTheDocument();
  });

  it('disables Add to Cart once the cart already holds the product at its stock limit (design-review Finding 1, AC-3)', async () => {
    vi.spyOn(cartApi, 'getCart').mockResolvedValue({
      cartId: 'c1',
      items: [{ itemId: 'i1', productId: 'p1', name: 'Toy car', unitPrice: 9.99, quantity: 5, lineTotal: 49.95, availableQuantity: 5 }],
      itemCount: 5,
      total: 49.95,
      currency: 'USD',
      updatedAt: '',
    });

    renderProductPage();

    await waitFor(() => expect(screen.getByText('Add to Cart')).toBeDisabled());
    expect(screen.getByText('Cart is at the maximum available stock for this item.')).toBeInTheDocument();
  });

  it('shows an out-of-stock message if the add request returns 409 (race with depletion)', async () => {
    vi.spyOn(cartApi, 'addItem').mockRejectedValue(
      new ApiError(409, { code: 'INSUFFICIENT_STOCK', message: 'Out of stock.', correlationId: 'x' }),
    );

    renderProductPage();
    await userEvent.click(await screen.findByText('Add to Cart'));

    expect(await screen.findByText('This item is out of stock.')).toBeInTheDocument();
  });
});
