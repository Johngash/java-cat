package com.jon.rmi;

import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

/**
 * Standalone RMI server process binding {@link HeadOfficeService} on port 1099.
 */
public class HeadOfficeServer {

    public static void main(String[] args) {
        try {
            HeadOfficeService service = new HeadOfficeServiceImpl();
            Registry registry = LocateRegistry.createRegistry(HeadOfficeService.PORT);
            registry.rebind(HeadOfficeService.BIND_NAME, service);
            System.out.println("Ndagani Head Office RMI Server running on port " + HeadOfficeService.PORT
                    + " (bound as '" + HeadOfficeService.BIND_NAME + "').");
        } catch (RemoteException e) {
            System.err.println("Failed to start Head Office RMI server: " + e.getMessage());
            System.exit(1);
        }
    }
}
