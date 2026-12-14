package com.ecart.cartservice.exception;

/**
 * Thrown only when availableQuantity is 0 - nothing can be added.
 * A partial clamp (0 &lt; availableQuantity &lt; requested) is not an error
 * for ECART-2; it is a successful, clamped add (see CartService).
 */
public class InsufficientStockException extends RuntimeException {

    private final int availableQuantity;

    public InsufficientStockException(int availableQuantity) {
        super("No stock available.");
        this.availableQuantity = availableQuantity;
    }

    public int getAvailableQuantity() {
        return availableQuantity;
    }
}
