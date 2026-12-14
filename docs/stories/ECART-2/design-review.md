# Design Review — ECART-2

Senior review of `architecture.md` against `docs/architecture-overview.md`
and `requirements.md`.

## Findings

| # | Area | Rating | Finding | Recommended fix | Decision |
| --- | --- | --- | --- | --- | --- |
| 1 | Requirement coverage (AC-3) | Medium | Product page only disables **Add to Cart** when the product is fully out of stock (`availableQuantity == 0`). Once the cart already holds the product at its stock limit, a further click still round-trips to the server for a no-op clamp+message, a looser read of AC-3 ("the system does not permit further quantity increases"). | Also disable/grey **Add to Cart** once the cart's quantity for that product already equals `availableQuantity` (CartContext already holds both values). | **Accepted** |
| 2 | Error handling / consistency with overview | Medium | `POST /api/cart/items`'s error list (`400/404/409(stock)`) omits `409 CONCURRENT_UPDATE`, which the overview's cross-cutting concurrency rule (optimistic locking on `cart`/`inventory` versions) applies to every cart write. | List `409 CONCURRENT_UPDATE` as a reused error for this endpoint; frontend reloads the cart on it, per overview §6. | **Accepted** |
| 3 | Testability (informational) | Low | The example clamp message `"Only N left in stock."` reads as prescribed wording, but requirements only mandate "a clear message containing the remaining stock count." | Label the string as illustrative, not prescribed, so tests assert on content (remaining count present) rather than exact wording. | No action required (informational; not a High/Medium needing accept/reject) |

No notable gaps found in **security**, **scalability**, or **dependencies**:
this story adds no new service dependency and reuses existing auth,
guest-cart, and per-write-transaction handling unchanged from the overview.

## Agreed design decisions

- The Product page disables **Add to Cart** both when the product is fully
  out of stock (`availableQuantity == 0`) and when the cart's existing
  quantity for that product already equals `availableQuantity`.
- `POST /api/cart/items` reuses the overview's existing
  `409 CONCURRENT_UPDATE` behavior (lost optimistic-lock update → frontend
  reloads the cart), in addition to `400 VALIDATION_ERROR`,
  `404 PRODUCT_NOT_FOUND`, and `409 INSUFFICIENT_STOCK`.

## Changes applied to architecture.md

- **Components touched → Product page**: added that the button also
  disables when the cart already holds the product at its stock limit
  (Finding 1).
- **APIs added or changed → `POST /api/cart/items` → Errors**: added
  `409 CONCURRENT_UPDATE` (Finding 2).
