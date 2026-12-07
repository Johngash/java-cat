# Ndagani Agrovet POS

Desktop Point of Sale, Swing Back Office, and Java RMI Head Office synchronization system for **Ndagani Agrovet**, backed by a shared MariaDB/MySQL database (`ndagani_pos`).

## Architecture

- **Models (`com.jon.model`):** `User`, `Role`, `Product`, `Sale`, `SaleItem`, immutable `Receipt`, and immutable `Serializable` `PriceUpdate`.
- **Persistence (`com.jon.util`, `com.jon.dao`, `com.jon.dao.jdbc`):** `DBConnection` reads `src/main/resources/db.properties`. `UserDaoJdbc`, `ProductDaoJdbc`, and `SaleDaoJdbc` use parameterized `PreparedStatement` queries. `SaleDaoJdbc.saveSale()` locks product rows (`FOR UPDATE`), checks stock, deducts stock, and inserts into `sales` and `sale_items` within a single JDBC transaction (rolling back on `InsufficientStockException` or SQL errors).
- **Security (`com.jon.util.PasswordHasher`):** Salted `PBKDF2WithHmacSHA256` password hashing and verification. Login locks out for 30 seconds after 3 consecutive failed attempts.
- **Payments (`com.jon.payment`):** Abstract `Payment.process(double)` with `CashPayment` (computes change) and `MpesaPayment` (validates a 10-character alphanumeric transaction code).
- **POS Client (`com.jon.viewmodel`, `com.jon.view`):** JavaFX MVVM (`PosViewModel`, `PosApp`, `Launcher`, `LoginController`, `MainController`, `PosController`) with role-based menus (`CASHIER`, `SUPERVISOR`, `ADMIN`), validated cart quantities (red border on invalid input), observable total, and background `Task` checkout.
- **Back Office (`com.jon.backoffice`):** Swing application (`BackOfficeApp`, `ProductForm`, `ProductTableModel`, `PriceCellRenderer`, `SalesReportWorker`) featuring `GridBagLayout` inside `BorderLayout`, `KES 1,250.00` price formatting, red highlighting when `stock <= reorderLevel`, and `SwingWorker` daily sales reports.
- **Head Office RMI (`com.jon.rmi`):** `HeadOfficeServer` exposes `HeadOfficeService` on port `1099`; `SyncService` pulls price updates and submits the day's total in the background, reporting `"Head office offline"` gracefully when unreachable.

## Database Setup

1. Ensure MariaDB/MySQL is running and load the schema:
   ```bash
   mariadb -u root -p < src/main/resources/schema.sql
   ```
2. Configure credentials in `src/main/resources/db.properties`:
   ```properties
   db=jdbc:mysql://localhost:3306/ndagani_pos
   username=root
   password=YOUR_PASSWORD
   ```

## Default Demo Users

When the `users` table is empty, launching `PosApp` seeds three accounts automatically:

| Username | Password | Role | Access |
|---|---|---|---|
| `cashier` | `cashier123` | `CASHIER` | POS selling only |
| `supervisor` | `super123` | `SUPERVISOR` | POS selling, View Stock Levels, Sync with Head Office |
| `admin` | `admin123` | `ADMIN` | All supervisor capabilities + Open Back Office |

## Running the Three Programs

Compile first:
```bash
mvn compile
```

1. **Start Head Office RMI Server (port 1099):**
   ```bash
   mvn exec:java -Dexec.mainClass="com.jon.rmi.HeadOfficeServer"
   ```
2. **Start POS Client (JavaFX via `Launcher`):**
   ```bash
   mvn exec:java -Dexec.mainClass="com.jon.view.Launcher"
   ```
3. **Start Back Office (Swing, standalone or from Admin menu in POS):**
   ```bash
   mvn exec:java -Dexec.mainClass="com.jon.backoffice.BackOfficeApp"
   ```

## Generating Javadoc

```bash
mvn javadoc:javadoc
```
