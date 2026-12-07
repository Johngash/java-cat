package com.jon.payment;

import com.jon.model.Receipt;
import com.jon.model.Sale;
import com.jon.model.SaleItem;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Cash payment processor that validates tendered cash and calculates change.
 */
public class CashPayment extends Payment {
    private final double amountTendered;

    public CashPayment(double amountTendered) {
        this.amountTendered = amountTendered;
    }

    public CashPayment(double amountTendered, int saleId, LocalDateTime saleTime,
                       String cashierName, List<SaleItem> items) {
        super(saleId, saleTime, cashierName, items);
        this.amountTendered = amountTendered;
    }

    public double getAmountTendered() {
        return amountTendered;
    }

    @Override
    public String getPaymentMethod() {
        return Sale.METHOD_CASH;
    }

    @Override
    public Receipt process(double total) {
        if (total < 0) {
            throw new IllegalArgumentException("Sale total cannot be negative.");
        }
        if (amountTendered + 1e-6 < total) {
            throw new IllegalArgumentException(String.format(
                    "Insufficient cash tendered: KES %,.2f for total KES %,.2f", amountTendered, total));
        }
        double change = Math.max(0.0, amountTendered - total);
        return new Receipt(
                getSaleId(),
                getSaleTime(),
                getCashierName(),
                Sale.METHOD_CASH,
                "",
                getItems(),
                total,
                amountTendered,
                change
        );
    }
}
