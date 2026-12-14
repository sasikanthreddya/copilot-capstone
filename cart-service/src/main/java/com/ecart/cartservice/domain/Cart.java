package com.ecart.cartservice.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "cart")
public class Cart {

    @Id
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "owner_type", nullable = false)
    private OwnerType ownerType;

    @Column(name = "shopper_id")
    private String shopperId;

    @Column(name = "guest_token")
    private UUID guestToken;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    private long version;

    @OneToMany(mappedBy = "cart", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<CartItem> items = new ArrayList<>();

    protected Cart() {
        // JPA
    }

    private Cart(UUID id, OwnerType ownerType, String shopperId, UUID guestToken, Instant now) {
        this.id = id;
        this.ownerType = ownerType;
        this.shopperId = shopperId;
        this.guestToken = guestToken;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public static Cart newShopperCart(String shopperId) {
        Instant now = Instant.now();
        return new Cart(UUID.randomUUID(), OwnerType.SHOPPER, shopperId, null, now);
    }

    public static Cart newGuestCart() {
        Instant now = Instant.now();
        return new Cart(UUID.randomUUID(), OwnerType.GUEST, null, UUID.randomUUID(), now);
    }

    public UUID getId() {
        return id;
    }

    public OwnerType getOwnerType() {
        return ownerType;
    }

    public String getShopperId() {
        return shopperId;
    }

    public UUID getGuestToken() {
        return guestToken;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public List<CartItem> getItems() {
        return items;
    }

    public void touch() {
        this.updatedAt = Instant.now();
    }

    /**
     * Matches only an {@code ACTIVE} line, so a soft-removed line for the
     * same product (ECART-3, still within its undo window) does not block
     * adding or updating a new active line.
     */
    public CartItem findActiveItemByProductId(UUID productId) {
        return items.stream()
                .filter(CartItem::isActive)
                .filter(item -> item.getProductId().equals(productId))
                .findFirst()
                .orElse(null);
    }

    public CartItem findItemById(UUID itemId) {
        return items.stream()
                .filter(item -> item.getId().equals(itemId))
                .findFirst()
                .orElse(null);
    }

    public void addItem(CartItem item) {
        item.setCart(this);
        items.add(item);
    }

    /**
     * ECART-3: lazily purge soft-removed lines whose undo window has
     * passed (FR-11), on the next read or write for this cart. Relies on
     * {@code orphanRemoval = true} to delete the row.
     */
    public void purgeExpiredRemovedItems(Instant now) {
        items.removeIf(item -> item.isExpired(now));
    }

    /**
     * ECART-4: hard-remove a line (no undo), relying on the same
     * {@code orphanRemoval = true} mechanism as {@link #purgeExpiredRemovedItems}.
     * Caller is responsible for checking the item is {@code ACTIVE} first.
     */
    public void removeItem(UUID itemId) {
        items.removeIf(item -> item.getId().equals(itemId));
    }
}
