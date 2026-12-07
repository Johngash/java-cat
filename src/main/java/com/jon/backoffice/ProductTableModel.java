package com.jon.backoffice;

import com.jon.model.Product;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/**
 * Swing {@link AbstractTableModel} backing the product and stock table in the Back Office.
 */
public class ProductTableModel extends AbstractTableModel {
    private static final String[] COLUMNS = {
            "ID", "Name", "Category", "Unit Price", "Stock", "Reorder Level"
    };

    private final List<Product> products = new ArrayList<>();

    public void setProducts(List<Product> updated) {
        products.clear();
        if (updated != null) {
            products.addAll(updated);
        }
        fireTableDataChanged();
    }

    public Product getProductAt(int rowIndex) {
        return products.get(rowIndex);
    }

    @Override
    public int getRowCount() {
        return products.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        return switch (columnIndex) {
            case 0, 4, 5 -> Integer.class;
            case 3 -> Double.class;
            default -> String.class;
        };
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Product p = products.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> p.getProductId();
            case 1 -> p.getName();
            case 2 -> p.getCategory();
            case 3 -> p.getUnitPrice();
            case 4 -> p.getStock();
            case 5 -> p.getReorderLevel();
            default -> "";
        };
    }
}
