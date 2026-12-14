package com.ecart.cartservice.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "cart_item")
public class CartItem {

    static final Duration UNDO_WINDOW = Duration.ofHours(1);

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

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ItemStatus status;

    @Column(name = "removed_at")
    private Instant removedAt;

    @Column(name = "undo_expires_at")
    private Instant undoExpiresAt;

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
        item.status = ItemStatus.ACTIVE;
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

    public ItemStatus getStatus() {
        return status;
    }

    public boolean isActive() {
        return status == ItemStatus.ACTIVE;
    }

    public Instant getUndoExpiresAt() {
        return undoExpiresAt;
    }

    /**
     * ECART-3 FR-9/FR-11: soft-remove instead of deleting, with a 1-hour
     * undo window.
     */
    public void softRemove(Instant now) {
        this.status = ItemStatus.REMOVED;
        this.removedAt = now;
        this.undoExpiresAt = now.plus(UNDO_WINDOW);
    }

    /**
     * ECART-3 FR-9: restore a soft-removed line within its undo window.
     * Caller is responsible for checking {@link #isExpired(Instant)} and
     * current stock before calling this.
     */
    public void restore() {
        this.status = ItemStatus.ACTIVE;
        this.removedAt = null;
        this.undoExpiresAt = null;
    }

    public boolean isExpired(Instant now) {
        return status == ItemStatus.REMOVED && undoExpiresAt != null && now.isAfter(undoExpiresAt);
    }

    void setCart(Cart cart) {
        this.cart = cart;
    }
}
