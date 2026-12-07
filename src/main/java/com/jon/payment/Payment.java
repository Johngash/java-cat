package com.jon.payment;

import com.jon.model.Receipt;
import com.jon.model.SaleItem;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Base abstraction for payment processors that produce a {@link Receipt}.
 */
public abstract class Payment {
    private int saleId;
    private LocalDateTime saleTime = LocalDateTime.now();
    private String cashierName = "";
    private List<SaleItem> items = List.of();

    protected Payment() {
    }

    protected Payment(int saleId, LocalDateTime saleTime, String cashierName, List<SaleItem> items) {
        withSaleDetails(saleId, saleTime, cashierName, items);
    }

    /**
     * Attaches sale metadata so the generated {@link Receipt} includes line items and cashier details.
     */
    public Payment withSaleDetails(int saleId, LocalDateTime saleTime, String cashierName, List<SaleItem> items) {
        this.saleId = saleId;
        this.saleTime = saleTime != null ? saleTime : LocalDateTime.now();
        this.cashierName = cashierName != null ? cashierName : "";
        this.items = items != null ? List.copyOf(items) : List.of();
        return this;
    }

    public int getSaleId() {
        return saleId;
    }

    public LocalDateTime getSaleTime() {
        return saleTime;
    }

    public String getCashierName() {
        return cashierName;
    }

    public List<SaleItem> getItems() {
        return items;
    }

    public abstract String getPaymentMethod();

    public String getMpesaCode() {
        return "";
    }

    /**
     * Validates and processes payment for {@code total} and returns an immutable {@link Receipt}.
     *
     * @param total total amount due in KES
     * @return the generated receipt
     */
    public abstract Receipt process(double total);
}
