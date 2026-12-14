const GUEST_TOKEN_KEY = 'ecart_guest_cart_token';

/**
 * Full JWT/OAuth sign-in is existing cross-cutting infra (overview section
 * 6), not part of ECART-2's task list - stubbed here as "no token" so the
 * cart falls back to the guest-token flow.
 */
export function getAccessToken(): string | null {
  return null;
}

export function getGuestCartToken(): string | null {
  return localStorage.getItem(GUEST_TOKEN_KEY);
}

export function setGuestCartToken(token: string): void {
  localStorage.setItem(GUEST_TOKEN_KEY, token);
}
