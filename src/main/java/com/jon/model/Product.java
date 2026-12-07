package com.jon.model;

/**
 * Represents an inventory product sold at Ndagani Agrovet.
 */
public class Product {
    private int productId;
    private String name;
    private String category;
    private double unitPrice;
    private int stock;
    private int reorderLevel;

    public Product() {
    }

    public Product(int productId, String name, String category, double unitPrice, int stock, int reorderLevel) {
        this.productId = productId;
        this.name = name;
        this.category = category;
        this.unitPrice = unitPrice;
        this.stock = stock;
        this.reorderLevel = reorderLevel;
    }

    public Product(String name, String category, double unitPrice, int stock, int reorderLevel) {
        this(0, name, category, unitPrice, stock, reorderLevel);
    }

    public int getProductId() {
        return productId;
    }

    public void setProductId(int productId) {
        this.productId = productId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(double unitPrice) {
        this.unitPrice = unitPrice;
    }

    public int getStock() {
        return stock;
    }

    public void setStock(int stock) {
        this.stock = stock;
    }

    public int getReorderLevel() {
        return reorderLevel;
    }

    public void setReorderLevel(int reorderLevel) {
        this.reorderLevel = reorderLevel;
    }

    /**
     * Returns true when stock has reached or fallen below the configured reorder level.
     */
    public boolean isLowStock() {
        return stock <= reorderLevel;
    }

    @Override
    public String toString() {
        return name + " (KES " + String.format("%,.2f", unitPrice) + ", stock: " + stock + ")";
    }
}
