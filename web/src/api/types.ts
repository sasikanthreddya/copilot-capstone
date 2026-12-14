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

export interface RemovedItemResponse {
  itemId: string;
  productId: string;
  name: string;
  quantity: number;
  /** ISO timestamp; past this, undo is no longer available (ECART-3 FR-11). */
  undoExpiresAt: string;
}

export interface SuggestedProductResponse {
  productId: string;
  name: string;
  unitPrice: number;
}

export interface OutOfStockItemResponse {
  itemId: string;
  productId: string;
  name: string;
  availableQuantity: number;
  message: string;
  suggestedProducts: SuggestedProductResponse[];
}

export interface CartResponse {
  cartId: string;
  items: CartItemResponse[];
  itemCount: number;
  total: number;
  currency: string;
  updatedAt: string;
  /** ECART-3 FR-9: a line the request just soft-removed (quantity to 0, or out of stock). Additive/optional - absent on responses that predate ECART-3. */
  removedItems?: RemovedItemResponse[];
  /** ECART-3 FR-10: a line found out of stock during this request. Additive/optional - absent on responses that predate ECART-3. */
  outOfStockItems?: OutOfStockItemResponse[];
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
