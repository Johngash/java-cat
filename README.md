# Ndagani Agrovet POS

Desktop Point of Sale, Swing Back Office, and Java RMI Head Office synchronization system for **Ndagani Agrovet**, backed by a shared MySQL/MariaDB database (`ndagani_pos`).

## Architecture Diagram

```
+-----------------------+      +------------------------+
|  JavaFX POS Client    |      |   Swing Back Office    |
|  (MVVM, FXML, Tasks)  |      | (Admin: CRUD, Reports) |
+-----------+-----------+      +-----------+------------+
            |                              |
            |  RMI (port 1099)             |
            v                              |
+-----------------------+                  |
| HeadOfficeServer      |                  |
| (HeadOfficeService)   |                  |
+-----------+-----------+                  |
            |                              |
            +--------------+---------------+
                           |
                           v
           +-------------------------------+
           | Shared DAO Layer (JDBC)       |
           | UserDao, ProductDao, SaleDao  |
           | DBConnection (db.properties)  |
           +---------------+---------------+
                           |
                           v
           +-------------------------------+
           | MySQL / MariaDB (ndagani_pos) |
           | users, products,              |
           | sales, sale_items             |
           +-------------------------------+
```

## Architecture Overview

- **Models (`com.jon.model`):** `User`, `Role`, `Product`, `Sale`, `SaleItem`, `ProductSalesSummary`, immutable `Receipt`, and immutable `Serializable` `PriceUpdate`.
- **Persistence (`com.jon.util`, `com.jon.dao`, `com.jon.dao.jdbc`):** `DBConnection` reads `src/main/resources/db.properties`. `UserDaoJdbc`, `ProductDaoJdbc`, and `SaleDaoJdbc` use parameterized `PreparedStatement` queries. `SaleDaoJdbc.saveSale()` locks product rows (`FOR UPDATE`), checks stock, deducts stock, and inserts into `sales` and `sale_items` within a single JDBC transaction (rolling back on `InsufficientStockException` or SQL errors).
- **Security (`com.jon.util.PasswordHasher`):** Salted `PBKDF2WithHmacSHA256` password hashing and constant-time verification. Login locks out for 30 seconds after 3 consecutive failed attempts.
- **Payments (`com.jon.payment`):** Abstract `Payment.process(double)` returning an immutable `Receipt`, implemented by `CashPayment` (computes change) and `MpesaPayment` (validates a 10-character alphanumeric transaction code).
- **POS Client (`com.jon.viewmodel`, `com.jon.view`):** JavaFX MVVM (`PosViewModel`, `PosApp`, `Launcher`, `LoginController`, `MainController`, `PosController`) with role-based menus (`CASHIER`, `SUPERVISOR`, `ADMIN`), live quantity validation (red border via `.invalid-input` CSS), observable cart total, and background `Task`s with `ProgressIndicator`s.
- **Back Office (`com.jon.backoffice`):** Swing `JFrame` (`BackOfficeApp`, `ProductForm`, `ProductTableModel`, `PriceCellRenderer`, `SalesReportWorker`) featuring a `JMenuBar`, `GridBagLayout` inside `BorderLayout`, `KES 1,250.00` price formatting, red highlighting when `stock <= reorderLevel`, and a per-product daily sales report `JTable` loaded in a `SwingWorker` using `publish()`/`process()` for the `JProgressBar` and `done()` to populate the table.
- **Head Office RMI (`com.jon.rmi`):** `HeadOfficeServer` exposes `HeadOfficeService` (`getPriceUpdates()` and `submitDailyTotal(String branchCode, LocalDate date, double total)`) on port `1099`; `SyncService` applies price updates via `ProductDao` and submits today's total, displaying `"Head office offline"` gracefully when unreachable.

## Would Hibernate/JPA Suit Better Than Plain JDBC?

For this small, four-table desktop POS (`users`, `products`, `sales`, `sale_items`), **plain JDBC with DAOs is arguably a better fit than Hibernate/JPA**, though JPA becomes attractive if the system grows:

- **Why plain JDBC fits well here:**
  - **Low startup and memory overhead:** A counter POS and Swing tool start quickly without building a Hibernate `SessionFactory` or scanning entities.
  - **Explicit transaction and locking control:** In `SaleDaoJdbc.saveSale()`, we need exact row-level locking (`SELECT ... FOR UPDATE`), conditional stock deduction (`UPDATE products SET stock = stock - ? WHERE product_id = ? AND stock >= ?`), and immediate rollback with zero ORM dirty-checking surprises or first-level cache staleness across the separate JavaFX and Swing processes.
  - **Simple aggregate reporting:** Queries like `findProductSalesByDate()` (`SUM(si.quantity)` / `SUM(si.line_total)` grouped by product) map cleanly to `PreparedStatement` without JPQL/Criteria boilerplate.
- **When Hibernate/JPA would suit better:**
  - If the domain expanded to dozens of tables, complex object graphs (suppliers, purchase orders, multi-branch stock transfers, audit trails), or database-agnostic migrations, JPA would eliminate manual `ResultSet` mapping and repetitive CRUD SQL.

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
