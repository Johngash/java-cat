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
    /** Registry binding name for the head office service. */
    String BIND_NAME = "HeadOfficeService";
    /** TCP port on which the RMI registry listens. */
    int PORT = 1099;

    /**
     * Supplies pending product price updates from head office.
     *
     * @return list of immutable {@link PriceUpdate} instructions
     * @throws RemoteException if a remote communication error occurs
     */
    List<PriceUpdate> getPriceUpdates() throws RemoteException;

    /**
     * Receives the shop's daily sales total for a given branch and date.
     *
     * @param branchCode identifier of the reporting shop branch
     * @param date       calendar date of the reported sales total
     * @param total      total sales amount in KES
     * @throws RemoteException if a remote communication error occurs
     */
    void submitDailyTotal(String branchCode, LocalDate date, double total) throws RemoteException;
}
