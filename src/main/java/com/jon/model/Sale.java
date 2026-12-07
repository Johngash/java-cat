package com.jon.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents a completed point-of-sale transaction and its line items.
 */
public class Sale {
    public static final String METHOD_CASH = "CASH";
    public static final String METHOD_MPESA = "MPESA";

    private int saleId;
    private int userId;
    private String username;
    private LocalDateTime saleTime;
    private String paymentMethod;
    private String mpesaCode;
    private double total;
    private List<SaleItem> items = new ArrayList<>();

    public Sale() {
    }

    public Sale(int saleId, int userId, LocalDateTime saleTime, String paymentMethod, String mpesaCode,
                double total, List<SaleItem> items) {
        this.saleId = saleId;
        this.userId = userId;
        this.saleTime = saleTime;
        this.paymentMethod = paymentMethod;
        this.mpesaCode = mpesaCode != null ? mpesaCode : "";
        this.total = total;
        setItems(items);
    }

    public Sale(int userId, LocalDateTime saleTime, String paymentMethod, String mpesaCode,
                double total, List<SaleItem> items) {
        this(0, userId, saleTime, paymentMethod, mpesaCode, total, items);
    }

    public int getSaleId() {
        return saleId;
    }

    public void setSaleId(int saleId) {
        this.saleId = saleId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public LocalDateTime getSaleTime() {
        return saleTime;
    }

    public void setSaleTime(LocalDateTime saleTime) {
        this.saleTime = saleTime;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getMpesaCode() {
        return mpesaCode;
    }

    public void setMpesaCode(String mpesaCode) {
        this.mpesaCode = mpesaCode != null ? mpesaCode : "";
    }

    public double getTotal() {
        return total;
    }

    public void setTotal(double total) {
        this.total = total;
    }

    public List<SaleItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public void setItems(List<SaleItem> items) {
        this.items = items != null ? new ArrayList<>(items) : new ArrayList<>();
    }
}
