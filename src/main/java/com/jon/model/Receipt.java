package com.jon.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

/**
 * Immutable receipt generated after a payment is processed.
 */
public final class Receipt {
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final int saleId;
    private final LocalDateTime saleTime;
    private final String cashierName;
    private final String paymentMethod;
    private final String mpesaCode;
    private final List<SaleItem> items;
    private final double total;
    private final double amountTendered;
    private final double change;

    public Receipt(int saleId, LocalDateTime saleTime, String cashierName, String paymentMethod,
                   String mpesaCode, List<SaleItem> items, double total, double amountTendered, double change) {
        this.saleId = saleId;
        this.saleTime = Objects.requireNonNull(saleTime, "saleTime must not be null");
        this.cashierName = cashierName != null ? cashierName : "";
        this.paymentMethod = Objects.requireNonNull(paymentMethod, "paymentMethod must not be null");
        this.mpesaCode = mpesaCode != null ? mpesaCode : "";
        this.items = items != null ? List.copyOf(items) : List.of();
        this.total = total;
        this.amountTendered = amountTendered;
        this.change = change;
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

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public String getMpesaCode() {
        return mpesaCode;
    }

    public List<SaleItem> getItems() {
        return items;
    }

    public double getTotal() {
        return total;
    }

    public double getAmountTendered() {
        return amountTendered;
    }

    public double getChange() {
        return change;
    }

    /**
     * Formats the receipt as human-readable text for display or printing.
     */
    public String formatText() {
        StringBuilder sb = new StringBuilder();
        sb.append("NDAGANI AGROVET POS\n");
        sb.append("Receipt #").append(saleId).append("\n");
        sb.append("Date: ").append(TIME_FORMAT.format(saleTime)).append("\n");
        if (!cashierName.isEmpty()) {
            sb.append("Cashier: ").append(cashierName).append("\n");
        }
        sb.append("----------------------------------------\n");
        for (SaleItem item : items) {
            sb.append(String.format("%-24s x%-3d %10s%n",
                    item.getProductName(),
                    item.getQuantity(),
                    String.format("KES %,.2f", item.getLineTotal())));
        }
        sb.append("----------------------------------------\n");
        sb.append(String.format("Total:           KES %,.2f%n", total));
        sb.append(String.format("Payment Method:  %s%n", paymentMethod));
        if (Sale.METHOD_MPESA.equals(paymentMethod)) {
            sb.append(String.format("M-Pesa Code:     %s%n", mpesaCode));
        } else {
            sb.append(String.format("Cash Tendered:   KES %,.2f%n", amountTendered));
            sb.append(String.format("Change:          KES %,.2f%n", change));
        }
        return sb.toString();
    }

    @Override
    public String toString() {
        return formatText();
    }
}
