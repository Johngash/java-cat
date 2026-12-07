package com.jon.model;

/**
 * Immutable summary of quantity sold and revenue per product for a daily sales report.
 */
public final class ProductSalesSummary {
    private final int productId;
    private final String productName;
    private final String category;
    private final int quantitySold;
    private final double totalAmount;

    public ProductSalesSummary(int productId, String productName, String category,
                               int quantitySold, double totalAmount) {
        this.productId = productId;
        this.productName = productName;
        this.category = category;
        this.quantitySold = quantitySold;
        this.totalAmount = totalAmount;
    }

    public int getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public String getCategory() {
        return category;
    }

    public int getQuantitySold() {
        return quantitySold;
    }

    public double getTotalAmount() {
        return totalAmount;
    }
}
