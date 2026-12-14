package com.ecart.cartservice.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "cart_item")
public class CartItem {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cart_id", nullable = false)
    private Cart cart;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "unit_price", nullable = false)
    private BigDecimal unitPrice;

    @Column(name = "added_at", nullable = false)
    private Instant addedAt;

    protected CartItem() {
        // JPA
    }

    public static CartItem newItem(UUID productId, int quantity, BigDecimal unitPrice) {
        CartItem item = new CartItem();
        item.id = UUID.randomUUID();
        item.productId = productId;
        item.quantity = quantity;
        item.unitPrice = unitPrice;
        item.addedAt = Instant.now();
        return item;
    }

    public UUID getId() {
        return id;
    }

    public UUID getProductId() {
        return productId;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public BigDecimal lineTotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    void setCart(Cart cart) {
        this.cart = cart;
    }
}
