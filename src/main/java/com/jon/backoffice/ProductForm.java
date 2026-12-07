package com.jon.backoffice;

import com.jon.dao.ProductDao;
import com.jon.model.Product;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.function.Supplier;

/**
 * Product add/edit/delete form built with {@link GridBagLayout} inside {@link BorderLayout}.
 */
public class ProductForm extends JPanel {
    private final JTextField nameField = new JTextField(22);
    private final JTextField categoryField = new JTextField(16);
    private final JTextField priceField = new JTextField(10);
    private final JTextField stockField = new JTextField(8);
    private final JTextField reorderField = new JTextField(8);

    private final JButton addButton = new JButton("Add Product");
    private final JButton updateButton = new JButton("Update Selected");
    private final JButton deleteButton = new JButton("Delete Selected");
    private final JButton clearButton = new JButton("Clear");

    private final ProductDao productDao;
    private final Runnable onDataChanged;
    private Integer selectedProductId;

    public ProductForm(ProductDao productDao, Runnable onDataChanged) {
        super(new BorderLayout(8, 8));
        this.productDao = productDao;
        this.onDataChanged = onDataChanged;

        setBorder(BorderFactory.createTitledBorder("Product Details"));
        add(buildFieldsPanel(), BorderLayout.CENTER);
        add(buildButtonsPanel(), BorderLayout.SOUTH);
        updateButtonStates();
    }

    private JPanel buildFieldsPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 6);
        gbc.anchor = GridBagConstraints.WEST;

        addRow(panel, gbc, 0, 0, "Name:", nameField, 1.0);
        addRow(panel, gbc, 0, 2, "Category:", categoryField, 0.5);
        addRow(panel, gbc, 1, 0, "Unit Price (KES):", priceField, 0.4);
        addRow(panel, gbc, 1, 2, "Stock:", stockField, 0.3);
        addRow(panel, gbc, 2, 0, "Reorder Level:", reorderField, 0.3);
        return panel;
    }

    private void addRow(JPanel panel, GridBagConstraints gbc, int row, int col,
                        String labelText, JTextField field, double weightX) {
        gbc.gridx = col;
        gbc.gridy = row;
        gbc.weightx = 0.0;
        gbc.fill = GridBagConstraints.NONE;
        panel.add(new JLabel(labelText), gbc);

        gbc.gridx = col + 1;
        gbc.weightx = weightX;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        panel.add(field, gbc);
    }

    private JPanel buildButtonsPanel() {
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));

        addButton.addActionListener(e -> handleAdd());
        updateButton.addActionListener(e -> handleUpdate());
        deleteButton.addActionListener(e -> handleDelete());
        clearButton.addActionListener(e -> clearForm());

        buttons.add(addButton);
        buttons.add(updateButton);
        buttons.add(deleteButton);
        buttons.add(clearButton);
        return buttons;
    }

    /**
     * Populates the form with the selected {@link Product}, or clears it if {@code null}.
     */
    public void populate(Product product) {
        if (product == null) {
            clearForm();
            return;
        }
        selectedProductId = product.getProductId();
        nameField.setText(product.getName());
        categoryField.setText(product.getCategory());
        priceField.setText(String.format("%.2f", product.getUnitPrice()));
        stockField.setText(String.valueOf(product.getStock()));
        reorderField.setText(String.valueOf(product.getReorderLevel()));
        updateButtonStates();
    }

    public void clearForm() {
        selectedProductId = null;
        nameField.setText("");
        categoryField.setText("");
        priceField.setText("");
        stockField.setText("");
        reorderField.setText("");
        updateButtonStates();
    }

    private void handleAdd() {
        Product product;
        try {
            product = parseProductFromFields(0);
        } catch (IllegalArgumentException ex) {
            showError("Validation Error", ex.getMessage());
            return;
        }
        runMutation(() -> {
            productDao.insert(product);
            return "Product added (ID " + product.getProductId() + ").";
        }, true);
    }

    private void handleUpdate() {
        if (selectedProductId == null) {
            showError("Selection Required", "Select a product row to update.");
            return;
        }
        Product product;
        try {
            product = parseProductFromFields(selectedProductId);
        } catch (IllegalArgumentException ex) {
            showError("Validation Error", ex.getMessage());
            return;
        }
        runMutation(() -> {
            boolean updated = productDao.update(product);
            return updated ? "Product updated." : "Product no longer exists.";
        }, true);
    }

    private void handleDelete() {
        if (selectedProductId == null) {
            showError("Selection Required", "Select a product row to delete.");
            return;
        }
        int choice = JOptionPane.showConfirmDialog(
                this,
                "Delete selected product (ID " + selectedProductId + ")?",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        int idToDelete = selectedProductId;
        runMutation(() -> {
            boolean deleted = productDao.delete(idToDelete);
            return deleted ? "Product deleted." : "Product not found.";
        }, true);
    }

    private void runMutation(ThrowingSupplier<String> action, boolean clearAfter) {
        setButtonsEnabled(false);
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                return action.get();
            }

            @Override
            protected void done() {
                setButtonsEnabled(true);
                try {
                    String message = get();
                    if (clearAfter) {
                        clearForm();
                    }
                    onDataChanged.run();
                    JOptionPane.showMessageDialog(ProductForm.this, message, "Success",
                            JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    showError("Database Error", cause.getMessage());
                }
            }
        }.execute();
    }

    private Product parseProductFromFields(int id) {
        String name = nameField.getText().trim();
        String category = categoryField.getText().trim();
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Product name is required.");
        }
        if (category.isEmpty()) {
            throw new IllegalArgumentException("Category is required.");
        }

        double price;
        try {
            price = Double.parseDouble(priceField.getText().trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Unit price must be a valid number.");
        }
        if (price < 0) {
            throw new IllegalArgumentException("Unit price cannot be negative.");
        }

        int stock;
        int reorder;
        try {
            stock = Integer.parseInt(stockField.getText().trim());
            reorder = Integer.parseInt(reorderField.getText().trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Stock and reorder level must be whole numbers.");
        }
        if (stock < 0 || reorder < 0) {
            throw new IllegalArgumentException("Stock and reorder level cannot be negative.");
        }

        return new Product(id, name, category, price, stock, reorder);
    }

    private void setButtonsEnabled(boolean enabled) {
        addButton.setEnabled(enabled);
        clearButton.setEnabled(enabled);
        if (enabled) {
            updateButtonStates();
        } else {
            updateButton.setEnabled(false);
            deleteButton.setEnabled(false);
        }
    }

    private void updateButtonStates() {
        boolean hasSelection = selectedProductId != null;
        updateButton.setEnabled(hasSelection);
        deleteButton.setEnabled(hasSelection);
    }

    private void showError(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE);
    }

    @FunctionalInterface
    private interface ThrowingSupplier<T> {
        T get() throws Exception;
    }
}
