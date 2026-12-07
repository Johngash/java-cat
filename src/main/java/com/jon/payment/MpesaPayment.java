package com.jon.payment;

import com.jon.model.Receipt;
import com.jon.model.Sale;
import com.jon.model.SaleItem;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

/**
 * M-Pesa payment processor requiring a valid 10-character transaction code.
 */
public class MpesaPayment extends Payment {
    private final String mpesaCode;

    public MpesaPayment(String mpesaCode) {
        this.mpesaCode = validateCode(mpesaCode);
    }

    public MpesaPayment(String mpesaCode, int saleId, LocalDateTime saleTime,
                        String cashierName, List<SaleItem> items) {
        super(saleId, saleTime, cashierName, items);
        this.mpesaCode = validateCode(mpesaCode);
    }

    private static String validateCode(String rawCode) {
        if (rawCode == null) {
            throw new IllegalArgumentException("M-Pesa code is required.");
        }
        String normalized = rawCode.trim().toUpperCase(Locale.ROOT);
        if (!normalized.matches("[A-Z0-9]{10}")) {
            throw new IllegalArgumentException("M-Pesa code must be exactly 10 alphanumeric characters.");
        }
        return normalized;
    }

    @Override
    public String getPaymentMethod() {
        return Sale.METHOD_MPESA;
    }

    @Override
    public String getMpesaCode() {
        return mpesaCode;
    }

    @Override
    public Receipt process(double total) {
        if (total < 0) {
            throw new IllegalArgumentException("Sale total cannot be negative.");
        }
        return new Receipt(
                getSaleId(),
                getSaleTime(),
                getCashierName(),
                Sale.METHOD_MPESA,
                mpesaCode,
                getItems(),
                total,
                total,
                0.0
        );
    }
}
