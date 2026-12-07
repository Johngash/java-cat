package com.jon.rmi;

import com.jon.model.PriceUpdate;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * RMI implementation of {@link HeadOfficeService} supplying price updates and recording daily totals.
 */
public class HeadOfficeServiceImpl extends UnicastRemoteObject implements HeadOfficeService {
    private static final long serialVersionUID = 1L;

    private final List<PriceUpdate> scheduledUpdates = List.of(
            new PriceUpdate(1, "Maize Seed H614 2kg", 475.00),
            new PriceUpdate(6, "DAP Fertilizer 50kg", 4650.00),
            new PriceUpdate(14, "Oxytetracycline 20% Injection 100ml", 950.00)
    );
    private final Map<String, Double> submittedTotals = new ConcurrentHashMap<>();

    /**
     * Exports this service object on an anonymous RMI port.
     *
     * @throws RemoteException if object export fails
     */
    public HeadOfficeServiceImpl() throws RemoteException {
        super();
    }

    @Override
    public List<PriceUpdate> getPriceUpdates() throws RemoteException {
        System.out.println("[HeadOffice] Sending " + scheduledUpdates.size() + " price update(s) to POS.");
        return scheduledUpdates;
    }

    @Override
    public void submitDailyTotal(String branchCode, LocalDate date, double total) throws RemoteException {
        String key = branchCode + ":" + date;
        submittedTotals.put(key, total);
        System.out.printf("[HeadOffice] Branch %s reported daily total for %s: KES %,.2f%n",
                branchCode, date, total);
    }

    /**
     * Returns an unmodifiable snapshot of submitted branch daily totals.
     *
     * @return map keyed by {@code branchCode:date}
     */
    public Map<String, Double> getSubmittedTotals() {
        return Map.copyOf(submittedTotals);
    }
}
