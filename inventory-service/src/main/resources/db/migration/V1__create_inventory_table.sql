CREATE TABLE inventory (
    product_id CHAR(36) NOT NULL PRIMARY KEY,
    available_quantity INT NOT NULL,
    version BIGINT NOT NULL DEFAULT 0
);
