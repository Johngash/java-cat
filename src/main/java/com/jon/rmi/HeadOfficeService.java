package com.jon.rmi;

import com.jon.model.PriceUpdate;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.util.List;

/**
 * Remote interface exposed by the Ndagani Agrovet Head Office RMI server on port 1099.
 */
public interface HeadOfficeService extends Remote {
    String BIND_NAME = "HeadOfficeService";
    int PORT = 1099;

    /**
     * Supplies pending product price updates from head office.
     */
    List<PriceUpdate> getPriceUpdates() throws RemoteException;

    /**
     * Receives the shop's daily sales total for {@code date}.
     */
    void submitDailyTotal(LocalDate date, double total) throws RemoteException;
}
