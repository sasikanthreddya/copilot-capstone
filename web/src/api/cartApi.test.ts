import { describe, expect, it, vi, beforeEach } from 'vitest';
import { addItem, getCart } from './cartApi';
import { ApiError } from './types';

describe('cartApi', () => {
  beforeEach(() => {
    localStorage.clear();
    vi.restoreAllMocks();
  });

  it('addItem posts productId and returns the cart', async () => {
    const cartResponse = {
      cartId: 'c1',
      items: [],
      itemCount: 1,
      total: 9.99,
      currency: 'USD',
      updatedAt: '2026-01-01T00:00:00Z',
    };
    const fetchMock = vi.fn().mockResolvedValue({
      ok: true,
      headers: new Headers(),
      json: async () => cartResponse,
    });
    vi.stubGlobal('fetch', fetchMock);

    const result = await addItem('p1');

    expect(fetchMock).toHaveBeenCalledWith(
      '/api/cart/items',
      expect.objectContaining({
        method: 'POST',
        body: JSON.stringify({ productId: 'p1' }),
      }),
    );
    expect(result).toEqual(cartResponse);
  });

  it('stores the guest cart token from the response header', async () => {
    const headers = new Headers();
    headers.set('X-Guest-Cart-Token', 'guest-token-123');
    const fetchMock = vi.fn().mockResolvedValue({
      ok: true,
      headers,
      json: async () => ({ cartId: 'c1', items: [], itemCount: 0, total: 0, currency: 'USD', updatedAt: '' }),
    });
    vi.stubGlobal('fetch', fetchMock);

    await addItem('p1');

    expect(localStorage.getItem('ecart_guest_cart_token')).toBe('guest-token-123');
  });

  it('throws ApiError with the response body on failure', async () => {
    const errorBody = { code: 'INSUFFICIENT_STOCK', message: 'Out of stock.', details: { availableQuantity: 0 }, correlationId: 'abc' };
    const fetchMock = vi.fn().mockResolvedValue({
      ok: false,
      status: 409,
      headers: new Headers(),
      json: async () => errorBody,
    });
    vi.stubGlobal('fetch', fetchMock);

    await expect(addItem('p1')).rejects.toBeInstanceOf(ApiError);
  });

  it('getCart issues a GET request', async () => {
    const fetchMock = vi.fn().mockResolvedValue({
      ok: true,
      headers: new Headers(),
      json: async () => ({ cartId: 'c1', items: [], itemCount: 0, total: 0, currency: 'USD', updatedAt: '' }),
    });
    vi.stubGlobal('fetch', fetchMock);

    await getCart();

    expect(fetchMock).toHaveBeenCalledWith('/api/cart', expect.objectContaining({ method: 'GET' }));
  });
});
