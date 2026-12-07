package com.jon.view;

import com.jon.backoffice.BackOfficeApp;
import com.jon.dao.ProductDao;
import com.jon.dao.jdbc.ProductDaoJdbc;
import com.jon.model.Product;
import com.jon.model.Role;
import com.jon.model.User;
import com.jon.rmi.SyncService;
import javafx.application.Platform;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import javax.swing.SwingUtilities;
import java.io.IOException;
import java.rmi.NotBoundException;
import java.rmi.RemoteException;
import java.util.List;

/**
 * Main shell controller enforcing role-based menu visibility and coordinating POS, Stock, Sync, and Back Office actions.
 */
public class MainController {

    @FXML
    private BorderPane rootPane;
    @FXML
    private Menu operationsMenu;
    @FXML
    private MenuItem viewStockMenuItem;
    @FXML
    private MenuItem syncHeadOfficeMenuItem;
    @FXML
    private MenuItem openBackOfficeMenuItem;
    @FXML
    private Label userStatusLabel;
    @FXML
    private ProgressIndicator syncProgress;
    @FXML
    private Label syncStatusLabel;

    private final ProductDao productDao = new ProductDaoJdbc();
    private final SyncService syncService = new SyncService();
    private User currentUser;
    private PosController posController;

    /**
     * Configures role-restricted menus and embeds the POS screen for {@code user}.
     */
    public void setCurrentUser(User user) {
        this.currentUser = user;
        Role role = user.getRole();

        boolean canManageStockOrSync = role == Role.SUPERVISOR || role == Role.ADMIN;
        boolean isAdmin = role == Role.ADMIN;

        operationsMenu.setVisible(canManageStockOrSync);
        viewStockMenuItem.setVisible(canManageStockOrSync);
        syncHeadOfficeMenuItem.setVisible(canManageStockOrSync);
        openBackOfficeMenuItem.setVisible(isAdmin);

        userStatusLabel.setText("Signed in as: " + user.getUsername() + " (" + role + ")");
        loadPosCenter();
    }

    private void loadPosCenter() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("pos.fxml"));
            Parent posRoot = loader.load();
            posController = loader.getController();
            posController.setCurrentUser(currentUser);
            rootPane.setCenter(posRoot);
        } catch (IOException e) {
            showAlert(Alert.AlertType.ERROR, "Load Error", "Failed to load POS screen", e.getMessage());
        }
    }

    @FXML
    private void handleViewStock() {
        if (currentUser == null || currentUser.getRole() == Role.CASHIER) {
            return;
        }
        Task<List<Product>> task = new Task<>() {
            @Override
            protected List<Product> call() throws Exception {
                return productDao.findAll();
            }
        };
        task.setOnSucceeded(e -> showStockDialog(task.getValue()));
        task.setOnFailed(e -> showAlert(Alert.AlertType.ERROR, "Stock Error",
                "Failed to load stock levels", task.getException().getMessage()));

        Thread t = new Thread(task, "view-stock-thread");
        t.setDaemon(true);
        t.start();
    }

    @SuppressWarnings("unchecked")
    private void showStockDialog(List<Product> products) {
        TableView<Product> table = new TableView<>(FXCollections.observableArrayList(products));
        TableColumn<Product, String> nameCol = new TableColumn<>("Product");
        nameCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getName()));
        nameCol.setPrefWidth(240);

        TableColumn<Product, String> catCol = new TableColumn<>("Category");
        catCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCategory()));
        catCol.setPrefWidth(110);

        TableColumn<Product, String> priceCol = new TableColumn<>("Price");
        priceCol.setCellValueFactory(d -> new SimpleStringProperty(
                String.format("KES %,.2f", d.getValue().getUnitPrice())));
        priceCol.setPrefWidth(110);

        TableColumn<Product, Number> stockCol = new TableColumn<>("Stock");
        stockCol.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getStock()));
        stockCol.setPrefWidth(70);

        TableColumn<Product, Number> reorderCol = new TableColumn<>("Reorder Level");
        reorderCol.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getReorderLevel()));
        reorderCol.setPrefWidth(100);

        table.getColumns().addAll(nameCol, catCol, priceCol, stockCol, reorderCol);
        table.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(Product item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setStyle("");
                } else if (item.isLowStock()) {
                    setStyle("-fx-background-color: #ffebee; -fx-text-fill: #b71c1c;");
                } else {
                    setStyle("");
                }
            }
        });

        VBox box = new VBox(10, new Label("Low stock items (stock <= reorder level) are highlighted in red."), table);
        box.setPadding(new Insets(12));

        Stage dialog = new Stage();
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.initOwner(rootPane.getScene().getWindow());
        dialog.setTitle("Stock Levels");
        dialog.setScene(new Scene(box, 660, 440));
        dialog.show();
    }

    @FXML
    private void handleSyncHeadOffice() {
        if (currentUser == null || currentUser.getRole() == Role.CASHIER) {
            return;
        }
        setSyncBusy(true, "Syncing with head office...");

        Task<SyncService.SyncResult> syncTask = new Task<>() {
            @Override
            protected SyncService.SyncResult call() throws Exception {
                return syncService.syncWithHeadOffice();
            }
        };

        syncTask.setOnSucceeded(e -> {
            setSyncBusy(false, "Last sync complete");
            SyncService.SyncResult result = syncTask.getValue();
            if (posController != null) {
                posController.refreshProducts();
            }
            String summary = String.format(
                    "Price updates applied: %d%nToday's total submitted: KES %,.2f",
                    result.pricesUpdated(),
                    result.dailyTotalSubmitted()
            );
            syncStatusLabel.setText("Synced (" + result.pricesUpdated() + " price update(s))");
            showAlert(Alert.AlertType.INFORMATION, "Head Office Sync", "Sync completed successfully", summary);
        });

        syncTask.setOnFailed(e -> {
            setSyncBusy(false, "Head office offline");
            Throwable ex = syncTask.getException();
            if (ex instanceof RemoteException || ex instanceof NotBoundException) {
                syncStatusLabel.setText("Head office offline");
                showAlert(Alert.AlertType.WARNING, "Head Office Sync",
                        "Head office offline",
                        "Could not reach the Head Office RMI server. You can continue making sales offline.");
            } else {
                String msg = ex != null ? ex.getMessage() : "Unknown error";
                syncStatusLabel.setText("Sync failed");
                showAlert(Alert.AlertType.ERROR, "Sync Error", "Sync failed", msg);
            }
        });

        Thread worker = new Thread(syncTask, "rmi-sync-thread");
        worker.setDaemon(true);
        worker.start();
    }

    @FXML
    private void handleOpenBackOffice() {
        if (currentUser == null || currentUser.getRole() != Role.ADMIN) {
            return;
        }
        SwingUtilities.invokeLater(() -> BackOfficeApp.showWindow(false));
    }

    @FXML
    private void handleLogout() {
        try {
            Stage stage = (Stage) rootPane.getScene().getWindow();
            PosApp.showLoginScreen(stage);
        } catch (IOException e) {
            showAlert(Alert.AlertType.ERROR, "Logout Error", "Unable to return to login screen", e.getMessage());
        }
    }

    @FXML
    private void handleExit() {
        Platform.exit();
    }

    private void setSyncBusy(boolean busy, String statusText) {
        syncProgress.setVisible(busy);
        syncProgress.setManaged(busy);
        syncHeadOfficeMenuItem.setDisable(busy);
        syncStatusLabel.setText(statusText);
    }

    private void showAlert(Alert.AlertType type, String title, String header, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
