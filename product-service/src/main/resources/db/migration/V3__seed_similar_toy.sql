-- ECART-3: a same-category product so the "similar products" suggestion
-- (FR-10) has something to return for the Toy car demo product.
INSERT INTO product (id, sku, name, category, price, currency, active) VALUES
    ('33333333-3333-3333-3333-333333333333', 'TOY-BIKE-003', 'Toy bike', 'toys', 15.00, 'USD', TRUE);
