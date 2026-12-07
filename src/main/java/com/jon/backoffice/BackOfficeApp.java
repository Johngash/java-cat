package com.jon.backoffice;

import com.jon.dao.ProductDao;
import com.jon.dao.SaleDao;
import com.jon.dao.jdbc.ProductDaoJdbc;
import com.jon.dao.jdbc.SaleDaoJdbc;
import com.jon.model.Product;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Swing Back Office window for Admin inventory management and daily sales reporting.
 */
public class BackOfficeApp extends JFrame {
    private final ProductDao productDao = new ProductDaoJdbc();
    private final SaleDao saleDao = new SaleDaoJdbc();

    private final JTabbedPane tabs = new JTabbedPane();
    private final ProductTableModel productTableModel = new ProductTableModel();
    private final JTable productTable = new JTable(productTableModel);
    private ProductForm productForm;

    private final JTextField reportDateField = new JTextField(LocalDate.now().toString(), 12);
    private final JButton runReportButton = new JButton("Run Daily Report");
    private final JProgressBar reportProgressBar = new JProgressBar(0, 100);
    private final JLabel reportSummaryLabel = new JLabel("Select a date (YYYY-MM-DD) and run report.");
    private final DefaultTableModel reportTableModel = new DefaultTableModel(
            new String[]{"Product ID", "Product Name", "Category", "Qty Sold", "Amount (KES)"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }

        @Override
        public Class<?> getColumnClass(int columnIndex) {
            return switch (columnIndex) {
                case 0, 3 -> Integer.class;
                case 4 -> Double.class;
                default -> String.class;
            };
        }
    };
    private final JTable reportTable = new JTable(reportTableModel);

    public BackOfficeApp(boolean exitOnClose) {
        super("Ndagani Agrovet - Back Office (Admin)");
        setDefaultCloseOperation(exitOnClose ? JFrame.EXIT_ON_CLOSE : JFrame.DISPOSE_ON_CLOSE);
        setSize(960, 660);
        setLocationRelativeTo(null);

        setJMenuBar(buildMenuBar(exitOnClose));
        tabs.addTab("Products & Stock", buildProductsTab());
        tabs.addTab("Daily Sales Report", buildReportTab());
        setContentPane(tabs);

        loadProductsAsync();
    }

    private JMenuBar buildMenuBar(boolean exitOnClose) {
        JMenuBar menuBar = new JMenuBar();

        JMenu fileMenu = new JMenu("File");
        JMenuItem refreshItem = new JMenuItem("Refresh Products");
        refreshItem.addActionListener(e -> loadProductsAsync());
        JMenuItem closeItem = new JMenuItem(exitOnClose ? "Exit" : "Close");
        closeItem.addActionListener(e -> {
            if (exitOnClose) {
                System.exit(0);
            } else {
                dispose();
            }
        });
        fileMenu.add(refreshItem);
        fileMenu.addSeparator();
        fileMenu.add(closeItem);

        JMenu viewMenu = new JMenu("View");
        JMenuItem productsTabItem = new JMenuItem("Products & Stock");
        productsTabItem.addActionListener(e -> tabs.setSelectedIndex(0));
        JMenuItem reportTabItem = new JMenuItem("Daily Sales Report");
        reportTabItem.addActionListener(e -> tabs.setSelectedIndex(1));
        viewMenu.add(productsTabItem);
        viewMenu.add(reportTabItem);

        menuBar.add(fileMenu);
        menuBar.add(viewMenu);
        return menuBar;
    }

    private JPanel buildProductsTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        JButton refreshBtn = new JButton("Refresh Products");
        refreshBtn.addActionListener(e -> loadProductsAsync());
        topBar.add(refreshBtn);
        topBar.add(new JLabel("Red rows indicate stock at or below reorder level."));
        panel.add(topBar, BorderLayout.NORTH);

        configureProductTable();
        panel.add(new JScrollPane(productTable), BorderLayout.CENTER);

        productForm = new ProductForm(productDao, this::loadProductsAsync);
        panel.add(productForm, BorderLayout.SOUTH);

        return panel;
    }

    private void configureProductTable() {
        productTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        productTable.setAutoCreateRowSorter(true);
        productTable.setRowHeight(24);

        PriceCellRenderer textRenderer = new PriceCellRenderer(false);
        PriceCellRenderer numberRenderer = new PriceCellRenderer(false);
        PriceCellRenderer priceRenderer = new PriceCellRenderer(true);

        productTable.getColumnModel().getColumn(0).setCellRenderer(numberRenderer);
        productTable.getColumnModel().getColumn(1).setCellRenderer(textRenderer);
        productTable.getColumnModel().getColumn(2).setCellRenderer(textRenderer);
        productTable.getColumnModel().getColumn(3).setCellRenderer(priceRenderer);
        productTable.getColumnModel().getColumn(4).setCellRenderer(numberRenderer);
        productTable.getColumnModel().getColumn(5).setCellRenderer(numberRenderer);

        productTable.getColumnModel().getColumn(0).setPreferredWidth(50);
        productTable.getColumnModel().getColumn(1).setPreferredWidth(260);
        productTable.getColumnModel().getColumn(2).setPreferredWidth(120);
        productTable.getColumnModel().getColumn(3).setPreferredWidth(120);
        productTable.getColumnModel().getColumn(4).setPreferredWidth(80);
        productTable.getColumnModel().getColumn(5).setPreferredWidth(100);

        productTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int viewRow = productTable.getSelectedRow();
                if (viewRow >= 0) {
                    int modelRow = productTable.convertRowIndexToModel(viewRow);
                    Product selected = productTableModel.getProductAt(modelRow);
                    productForm.populate(selected);
                }
            }
        });
    }

    private JPanel buildReportTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        controls.add(new JLabel("Date (YYYY-MM-DD):"));
        controls.add(reportDateField);
        controls.add(runReportButton);

        reportProgressBar.setStringPainted(true);
        reportProgressBar.setVisible(false);
        controls.add(reportProgressBar);
        controls.add(reportSummaryLabel);

        runReportButton.addActionListener(e -> runDailyReport());
        panel.add(controls, BorderLayout.NORTH);

        configureReportTable();
        panel.add(new JScrollPane(reportTable), BorderLayout.CENTER);

        return panel;
    }

    private void configureReportTable() {
        reportTable.setAutoCreateRowSorter(true);
        reportTable.setRowHeight(24);
        reportTable.getColumnModel().getColumn(0).setPreferredWidth(80);
        reportTable.getColumnModel().getColumn(1).setPreferredWidth(280);
        reportTable.getColumnModel().getColumn(2).setPreferredWidth(140);
        reportTable.getColumnModel().getColumn(3).setPreferredWidth(90);
        reportTable.getColumnModel().getColumn(4).setPreferredWidth(140);

        reportTable.getColumnModel().getColumn(4).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                Object display = value instanceof Number n
                        ? String.format("KES %,.2f", n.doubleValue())
                        : value;
                Component c = super.getTableCellRendererComponent(table, display, isSelected, hasFocus, row, column);
                setHorizontalAlignment(SwingConstants.RIGHT);
                return c;
            }
        });
    }

    private void runDailyReport() {
        LocalDate date;
        try {
            date = LocalDate.parse(reportDateField.getText().trim());
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Enter date as YYYY-MM-DD.",
                    "Invalid Date", JOptionPane.WARNING_MESSAGE);
            return;
        }

        runReportButton.setEnabled(false);
        reportProgressBar.setValue(0);
        reportProgressBar.setVisible(true);
        reportSummaryLabel.setText("Loading sales report...");

        new SalesReportWorker(
                saleDao, date, reportProgressBar, runReportButton, reportSummaryLabel, reportTableModel, this
        ).execute();
    }

    private void loadProductsAsync() {
        new SwingWorker<List<Product>, Void>() {
            @Override
            protected List<Product> doInBackground() throws Exception {
                return productDao.findAll();
            }

            @Override
            protected void done() {
                try {
                    productTableModel.setProducts(get());
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(BackOfficeApp.this, cause.getMessage(),
                            "Database Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    /**
     * Opens the Swing Back Office window on the Event Dispatch Thread.
     *
     * @param exitOnClose {@code true} when launched standalone; {@code false} when opened from POS
     */
    public static void showWindow(boolean exitOnClose) {
        BackOfficeApp frame = new BackOfficeApp(exitOnClose);
        frame.setVisible(true);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> showWindow(true));
    }
}
