package com.jon.rmi;

import com.jon.dao.ProductDao;
import com.jon.dao.SaleDao;
import com.jon.dao.jdbc.ProductDaoJdbc;
import com.jon.dao.jdbc.SaleDaoJdbc;
import com.jon.model.PriceUpdate;

import java.rmi.NotBoundException;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Client-side synchronization service connecting to the Head Office RMI server.
 */
public class SyncService {
    /** Branch identifier submitted to Head Office. */
    public static final String DEFAULT_BRANCH_CODE = "NDAGANI-01";

    private final String host;
    private final int port;
    private final String branchCode;
    private final ProductDao productDao;
    private final SaleDao saleDao;

    /**
     * Creates a sync service targeting {@code localhost:1099} with default JDBC DAOs.
     */
    public SyncService() {
        this("localhost", HeadOfficeService.PORT, DEFAULT_BRANCH_CODE, new ProductDaoJdbc(), new SaleDaoJdbc());
    }

    /**
     * Creates a sync service with custom RMI target, branch code, and DAOs.
     *
     * @param host       RMI registry host
     * @param port       RMI registry port
     * @param branchCode branch identifier sent when submitting daily totals
     * @param productDao DAO used to apply incoming price updates
     * @param saleDao    DAO used to read the shop's daily sales total
     */
    public SyncService(String host, int port, String branchCode, ProductDao productDao, SaleDao saleDao) {
        this.host = host;
        this.port = port;
        this.branchCode = branchCode;
        this.productDao = productDao;
        this.saleDao = saleDao;
    }

    /**
     * Fetches price updates from head office, persists them via {@link ProductDao},
     * and submits today's sales total from {@link SaleDao}.
     *
     * @return summary of applied updates and submitted daily total
     * @throws RemoteException   if the Head Office RMI server cannot be reached
     * @throws NotBoundException if {@link HeadOfficeService#BIND_NAME} is not registered
     * @throws SQLException      if reading or updating the local database fails
     */
    public SyncResult syncWithHeadOffice() throws RemoteException, NotBoundException, SQLException {
        Registry registry = LocateRegistry.getRegistry(host, port);
        HeadOfficeService service = (HeadOfficeService) registry.lookup(HeadOfficeService.BIND_NAME);

        List<PriceUpdate> updates = service.getPriceUpdates();
        int updatedCount = 0;
        for (PriceUpdate update : updates) {
            if (productDao.updatePrice(update.getProductId(), update.getNewPrice())) {
                updatedCount++;
            }
        }

        LocalDate today = LocalDate.now();
        double dailyTotal = saleDao.getDailyTotal(today);
        service.submitDailyTotal(branchCode, today, dailyTotal);

        return new SyncResult(updatedCount, dailyTotal);
    }

    /**
     * Summary returned after a successful synchronization with Head Office.
     *
     * @param pricesUpdated       number of products whose price was updated
     * @param dailyTotalSubmitted today's total submitted to Head Office
     */
    public record SyncResult(int pricesUpdated, double dailyTotalSubmitted) {
    }
}
