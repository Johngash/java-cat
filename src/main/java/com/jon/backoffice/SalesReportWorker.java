package com.jon.backoffice;

import com.jon.dao.SaleDao;
import com.jon.model.ProductSalesSummary;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JProgressBar;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.Component;
import java.time.LocalDate;
import java.util.List;

/**
 * Background {@link SwingWorker} that loads daily per-product sales totals,
 * uses {@link #publish(Object[])} and {@link #process(List)} to update a {@link JProgressBar},
 * and fills the report table model in {@link #done()}.
 */
public class SalesReportWorker extends SwingWorker<List<ProductSalesSummary>, Integer> {
    private final SaleDao saleDao;
    private final LocalDate reportDate;
    private final JProgressBar progressBar;
    private final JButton triggerButton;
    private final JLabel summaryLabel;
    private final DefaultTableModel reportTableModel;
    private final Component parent;

    public SalesReportWorker(SaleDao saleDao, LocalDate reportDate,
                             JProgressBar progressBar, JButton triggerButton,
                             JLabel summaryLabel, DefaultTableModel reportTableModel,
                             Component parent) {
        this.saleDao = saleDao;
        this.reportDate = reportDate;
        this.progressBar = progressBar;
        this.triggerButton = triggerButton;
        this.summaryLabel = summaryLabel;
        this.reportTableModel = reportTableModel;
        this.parent = parent;
    }

    @Override
    protected List<ProductSalesSummary> doInBackground() throws Exception {
        publish(15);
        List<ProductSalesSummary> rows = saleDao.findProductSalesByDate(reportDate);
        publish(70);
        // Simulate brief aggregation step or prepare summary before filling table in done().
        publish(100);
        return rows;
    }

    @Override
    protected void process(List<Integer> chunks) {
        if (!chunks.isEmpty()) {
            int latest = chunks.get(chunks.size() - 1);
            progressBar.setIndeterminate(false);
            progressBar.setValue(latest);
        }
    }

    @Override
    protected void done() {
        progressBar.setValue(100);
        progressBar.setVisible(false);
        triggerButton.setEnabled(true);

        try {
            List<ProductSalesSummary> rows = get();
            reportTableModel.setRowCount(0);

            int totalUnits = 0;
            double grandTotal = 0.0;
            for (ProductSalesSummary row : rows) {
                totalUnits += row.getQuantitySold();
                grandTotal += row.getTotalAmount();
                reportTableModel.addRow(new Object[]{
                        row.getProductId(),
                        row.getProductName(),
                        row.getCategory(),
                        row.getQuantitySold(),
                        row.getTotalAmount()
                });
            }

            if (rows.isEmpty()) {
                summaryLabel.setText(reportDate + " — No sales recorded.");
            } else {
                summaryLabel.setText(String.format(
                        "%s — %d product(s), %d unit(s) sold | Grand Total: KES %,.2f",
                        reportDate, rows.size(), totalUnits, grandTotal));
            }
        } catch (Exception ex) {
            Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
            summaryLabel.setText("Failed to load report.");
            JOptionPane.showMessageDialog(parent, cause.getMessage(),
                    "Report Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
