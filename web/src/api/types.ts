export interface CartItemResponse {
  itemId: string;
  productId: string;
  name: string;
  unitPrice: number;
  quantity: number;
  lineTotal: number;
  availableQuantity: number;
  /** Present only on the item just clamped to availableQuantity (ECART-2 FR-5). */
  message?: string;
}

export interface CartResponse {
  cartId: string;
  items: CartItemResponse[];
  itemCount: number;
  total: number;
  currency: string;
  updatedAt: string;
}

export interface ApiErrorBody {
  code: string;
  message: string;
  details?: Record<string, unknown>;
  correlationId: string;
}

export class ApiError extends Error {
  constructor(
    public readonly status: number,
    public readonly body: ApiErrorBody,
  ) {
    super(body.message);
  }
}
