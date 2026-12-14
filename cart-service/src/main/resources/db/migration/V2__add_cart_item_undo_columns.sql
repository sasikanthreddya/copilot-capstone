-- ECART-3: soft-remove/undo support for cart_item.
-- A soft-removed row may coexist with a new ACTIVE row for the same
-- product while its undo window is open, so the old per-cart,
-- per-product uniqueness is now enforced in application code (CartService)
-- scoped to ACTIVE rows only, not in the schema.

ALTER TABLE cart_item
    ADD COLUMN status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    ADD COLUMN removed_at DATETIME(6) NULL,
    ADD COLUMN undo_expires_at DATETIME(6) NULL;

ALTER TABLE cart_item DROP INDEX uq_cart_item_cart_product;
