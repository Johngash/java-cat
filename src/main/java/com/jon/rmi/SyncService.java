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
    private final String host;
    private final int port;
    private final ProductDao productDao;
    private final SaleDao saleDao;

    public SyncService() {
        this("localhost", HeadOfficeService.PORT, new ProductDaoJdbc(), new SaleDaoJdbc());
    }

    public SyncService(String host, int port, ProductDao productDao, SaleDao saleDao) {
        this.host = host;
        this.port = port;
        this.productDao = productDao;
        this.saleDao = saleDao;
    }

    /**
     * Fetches price updates from head office, persists them via {@link ProductDao},
     * and submits today's sales total from {@link SaleDao}.
     *
     * @return summary of applied updates and submitted daily total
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
        service.submitDailyTotal(today, dailyTotal);

        return new SyncResult(updatedCount, dailyTotal);
    }

    /**
     * Summary returned after a successful synchronization with Head Office.
     */
    public record SyncResult(int pricesUpdated, double dailyTotalSubmitted) {
    }
}
