package com.jon.backoffice;

import com.jon.dao.SaleDao;
import com.jon.model.Sale;
import com.jon.model.SaleItem;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JProgressBar;
import javax.swing.JTextArea;
import javax.swing.SwingWorker;
import java.awt.Component;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Background {@link SwingWorker} that loads a daily sales report without freezing the Swing EDT.
 */
public class SalesReportWorker extends SwingWorker<List<Sale>, Void> {
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final SaleDao saleDao;
    private final LocalDate reportDate;
    private final JProgressBar progressBar;
    private final JButton triggerButton;
    private final JLabel summaryLabel;
    private final JTextArea reportArea;
    private final Component parent;

    public SalesReportWorker(SaleDao saleDao, LocalDate reportDate,
                             JProgressBar progressBar, JButton triggerButton,
                             JLabel summaryLabel, JTextArea reportArea, Component parent) {
        this.saleDao = saleDao;
        this.reportDate = reportDate;
        this.progressBar = progressBar;
        this.triggerButton = triggerButton;
        this.summaryLabel = summaryLabel;
        this.reportArea = reportArea;
        this.parent = parent;
    }

    @Override
    protected List<Sale> doInBackground() throws Exception {
        return saleDao.findByDate(reportDate);
    }

    @Override
    protected void done() {
        progressBar.setIndeterminate(false);
        progressBar.setVisible(false);
        triggerButton.setEnabled(true);

        try {
            List<Sale> sales = get();
            renderReport(sales);
        } catch (Exception ex) {
            Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
            summaryLabel.setText("Failed to load report.");
            JOptionPane.showMessageDialog(parent, cause.getMessage(),
                    "Report Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void renderReport(List<Sale> sales) {
        double cashTotal = 0.0;
        double mpesaTotal = 0.0;
        StringBuilder sb = new StringBuilder();
        sb.append("DAILY SALES REPORT - ").append(reportDate).append("\n");
        sb.append("==================================================================\n");

        if (sales.isEmpty()) {
            sb.append("No sales recorded on ").append(reportDate).append(".\n");
        } else {
            for (Sale sale : sales) {
                if (Sale.METHOD_CASH.equals(sale.getPaymentMethod())) {
                    cashTotal += sale.getTotal();
                } else {
                    mpesaTotal += sale.getTotal();
                }
                sb.append(String.format("Sale #%-4d | %s | Cashier: %-12s | %-5s %s | KES %,.2f%n",
                        sale.getSaleId(),
                        TIME_FMT.format(sale.getSaleTime()),
                        sale.getUsername() != null ? sale.getUsername() : String.valueOf(sale.getUserId()),
                        sale.getPaymentMethod(),
                        sale.getMpesaCode().isEmpty() ? "" : "(" + sale.getMpesaCode() + ")",
                        sale.getTotal()));

                for (SaleItem item : sale.getItems()) {
                    sb.append(String.format("    - %-36s x%-3d  KES %,.2f%n",
                            item.getProductName(), item.getQuantity(), item.getLineTotal()));
                }
            }
        }

        double grandTotal = cashTotal + mpesaTotal;
        sb.append("==================================================================\n");
        sb.append(String.format("Transactions: %d | Cash: KES %,.2f | M-Pesa: KES %,.2f | Total: KES %,.2f%n",
                sales.size(), cashTotal, mpesaTotal, grandTotal));

        summaryLabel.setText(String.format(
                "%s — %d sale(s) | Grand Total: KES %,.2f",
                reportDate, sales.size(), grandTotal));
        reportArea.setText(sb.toString());
        reportArea.setCaretPosition(0);
    }
}
