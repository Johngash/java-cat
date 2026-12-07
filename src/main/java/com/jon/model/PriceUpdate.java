package com.jon.model;

import java.io.Serializable;
import java.util.Objects;

/**
 * Immutable price update sent from the head office RMI service to the POS shop.
 */
public final class PriceUpdate implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int productId;
    private final String productName;
    private final double newPrice;

    public PriceUpdate(int productId, String productName, double newPrice) {
        if (productId <= 0) {
            throw new IllegalArgumentException("productId must be positive");
        }
        if (newPrice < 0) {
            throw new IllegalArgumentException("newPrice must not be negative");
        }
        this.productId = productId;
        this.productName = Objects.requireNonNull(productName, "productName must not be null");
        this.newPrice = newPrice;
    }

    public int getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public double getNewPrice() {
        return newPrice;
    }

    @Override
    public String toString() {
        return "PriceUpdate{productId=" + productId
                + ", productName='" + productName + '\''
                + ", newPrice=KES " + String.format("%,.2f", newPrice) + '}';
    }
}
