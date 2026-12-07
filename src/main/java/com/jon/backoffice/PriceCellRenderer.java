package com.jon.backoffice;

import com.jon.model.Product;

import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Color;
import java.awt.Component;

/**
 * Table cell renderer formatting prices as {@code KES 1,250.00} and highlighting
 * rows whose stock is at or below the reorder level in red.
 */
public class PriceCellRenderer extends DefaultTableCellRenderer {
    private static final Color LOW_STOCK_BG = new Color(255, 235, 238);
    private static final Color LOW_STOCK_FG = new Color(183, 28, 28);

    private final boolean formatAsPrice;

    public PriceCellRenderer() {
        this(true);
    }

    public PriceCellRenderer(boolean formatAsPrice) {
        this.formatAsPrice = formatAsPrice;
    }

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value,
                                                   boolean isSelected, boolean hasFocus,
                                                   int row, int column) {
        Object displayValue = value;
        if (formatAsPrice && value instanceof Number number) {
            displayValue = String.format("KES %,.2f", number.doubleValue());
        }

        Component c = super.getTableCellRendererComponent(table, displayValue, isSelected, hasFocus, row, column);

        if (formatAsPrice || value instanceof Number) {
            setHorizontalAlignment(SwingConstants.RIGHT);
        } else {
            setHorizontalAlignment(SwingConstants.LEFT);
        }

        if (!isSelected && table.getModel() instanceof ProductTableModel model) {
            int modelRow = table.convertRowIndexToModel(row);
            Product product = model.getProductAt(modelRow);
            if (product.isLowStock()) {
                c.setBackground(LOW_STOCK_BG);
                c.setForeground(LOW_STOCK_FG);
            } else {
                c.setBackground(table.getBackground());
                c.setForeground(table.getForeground());
            }
        }
        return c;
    }
}
