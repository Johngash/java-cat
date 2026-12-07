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
    private final Map<LocalDate, Double> submittedTotals = new ConcurrentHashMap<>();

    public HeadOfficeServiceImpl() throws RemoteException {
        super();
    }

    @Override
    public List<PriceUpdate> getPriceUpdates() throws RemoteException {
        System.out.println("[HeadOffice] Sending " + scheduledUpdates.size() + " price update(s) to POS.");
        return scheduledUpdates;
    }

    @Override
    public void submitDailyTotal(LocalDate date, double total) throws RemoteException {
        submittedTotals.put(date, total);
        System.out.printf("[HeadOffice] Received daily total for %s: KES %,.2f%n", date, total);
    }

    public Map<LocalDate, Double> getSubmittedTotals() {
        return Map.copyOf(submittedTotals);
    }
}
