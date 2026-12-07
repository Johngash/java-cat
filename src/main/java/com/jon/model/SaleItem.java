package com.jon.model;

/**
 * Represents a single line item in a sale or shopping cart.
 */
public class SaleItem {
    private int saleId;
    private int productId;
    private String productName;
    private double unitPrice;
    private int quantity;
    private double lineTotal;

    public SaleItem() {
    }

    public SaleItem(int saleId, int productId, String productName, double unitPrice, int quantity, double lineTotal) {
        this.saleId = saleId;
        this.productId = productId;
        this.productName = productName;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
        this.lineTotal = lineTotal;
    }

    public SaleItem(int productId, String productName, double unitPrice, int quantity) {
        this(0, productId, productName, unitPrice, quantity, unitPrice * quantity);
    }

    public int getSaleId() {
        return saleId;
    }

    public void setSaleId(int saleId) {
        this.saleId = saleId;
    }

    public int getProductId() {
        return productId;
    }

    public void setProductId(int productId) {
        this.productId = productId;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(double unitPrice) {
        this.unitPrice = unitPrice;
        recalculateLineTotal();
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
        recalculateLineTotal();
    }

    public double getLineTotal() {
        return lineTotal;
    }

    public void setLineTotal(double lineTotal) {
        this.lineTotal = lineTotal;
    }

    private void recalculateLineTotal() {
        this.lineTotal = this.unitPrice * this.quantity;
    }

    @Override
    public String toString() {
        return productName + " x" + quantity + " = KES " + String.format("%,.2f", lineTotal);
    }
}
