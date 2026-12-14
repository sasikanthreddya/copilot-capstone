-- Baseline cart/cart_item schema from docs/architecture-overview.md section 5.
-- Not a change introduced by ECART-2; required for CartService to run at all.

CREATE TABLE cart (
    id CHAR(36) NOT NULL,
    owner_type VARCHAR(16) NOT NULL,
    shopper_id VARCHAR(64) NULL,
    guest_token CHAR(36) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uq_cart_shopper_id (shopper_id),
    UNIQUE KEY uq_cart_guest_token (guest_token)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE cart_item (
    id CHAR(36) NOT NULL,
    cart_id CHAR(36) NOT NULL,
    product_id CHAR(36) NOT NULL,
    quantity INT NOT NULL,
    unit_price DECIMAL(12,2) NOT NULL,
    added_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_cart_item_cart FOREIGN KEY (cart_id) REFERENCES cart (id),
    CONSTRAINT uq_cart_item_cart_product UNIQUE (cart_id, product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
