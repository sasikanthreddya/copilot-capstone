# Design Review — ECART-3

Senior review of `architecture.md` against `docs/architecture-overview.md`
and `requirements.md`.

## Findings

| # | Area | Rating | Finding | Recommended fix | Decision |
| --- | --- | --- | --- | --- | --- |
| 1 | Error handling / consistency with overview | Medium | `PATCH /api/cart/items/{itemId}` and `POST /api/cart/items/{itemId}/restore` both write version-locked `cart`/`cart_item` rows, but their error lists only show `400/404` and `404/409(stock)` respectively — neither lists `409 CONCURRENT_UPDATE`, which the overview's cross-cutting concurrency rule (§6) applies to every cart write. | List `409 CONCURRENT_UPDATE` as a reused error for both endpoints. | **Accepted** |
| 2 | Correctness / race condition | Medium | FR-7 requires validating the typed quantity on every keystroke, so the Cart page calls `PATCH .../{itemId}` per keystroke. Fast typing (e.g. "1" then "12") can produce two in-flight requests whose responses arrive out of order; a stale response could overwrite the UI with an outdated quantity. | The Cart page tracks the latest request per item (sequence/token) and discards a response that is no longer the most recent in-flight request for that item. | **Accepted** |

No notable gaps found in **security**, **scalability**, or **dependencies**:
auth and guest-cart handling are reused unchanged; the new ProductService
call adds no new service dependency; the lazy purge of expired `REMOVED`
rows is bounded to the carts actually touched, matching the overview's
existing "no new scheduled job" pattern.

## Agreed design decisions

- `PATCH /api/cart/items/{itemId}` and `POST /api/cart/items/{itemId}/restore`
  both reuse the overview's existing `409 CONCURRENT_UPDATE` behavior (lost
  optimistic-lock update → frontend reloads the cart), in addition to their
  other listed errors.
- The Cart page's quantity control tracks a per-item request sequence (or
  token) for in-flight `PATCH .../{itemId}` calls, and discards a response
  that does not match the latest request sent for that item, so a stale
  response from an earlier keystroke can never overwrite a newer one.

## Changes applied to architecture.md

- **`PATCH /api/cart/items/{itemId}` → Errors**: added `409 CONCURRENT_UPDATE`
  (Finding 1).
- **`POST /api/cart/items/{itemId}/restore` → Errors**: added
  `409 CONCURRENT_UPDATE` (Finding 1).
- **Components touched → Cart page**: added the per-item request-sequencing
  rule for rapid keystroke-driven `PATCH` calls (Finding 2).
