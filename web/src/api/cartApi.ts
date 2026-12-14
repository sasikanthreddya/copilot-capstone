import { ApiError, ApiErrorBody, CartResponse } from './types';
import { getAccessToken, getGuestCartToken, setGuestCartToken } from './session';

const API_BASE = '/api/cart';

function authHeaders(): Record<string, string> {
  const token = getAccessToken();
  if (token) {
    return { Authorization: `Bearer ${token}` };
  }
  const guestToken = getGuestCartToken();
  return guestToken ? { 'X-Guest-Cart-Token': guestToken } : {};
}

async function handleResponse(response: Response): Promise<CartResponse> {
  const guestToken = response.headers.get('X-Guest-Cart-Token');
  if (guestToken) {
    setGuestCartToken(guestToken);
  }
  if (!response.ok) {
    const body = (await response.json()) as ApiErrorBody;
    throw new ApiError(response.status, body);
  }
  return (await response.json()) as CartResponse;
}

/** Reused without change (architecture.md); needed so CartContext has an initial cart to load. */
export async function getCart(): Promise<CartResponse> {
  const response = await fetch(API_BASE, {
    method: 'GET',
    headers: { ...authHeaders() },
  });
  return handleResponse(response);
}

/** ECART-2 T5: POST /api/cart/items, narrowed to { productId } only. */
export async function addItem(productId: string): Promise<CartResponse> {
  const response = await fetch(`${API_BASE}/items`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...authHeaders(),
    },
    body: JSON.stringify({ productId }),
  });
  return handleResponse(response);
}
