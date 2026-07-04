package com.attendance.server;

import com.attendance.common.AttendanceService;

import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Bootstrap class for the RMI server.
 *
 * <p>Responsibilities:</p>
 * <ul>
 *   <li>Start the {@code rmiregistry} on the requested port (defaults 1099).</li>
 *   <li>Create the shared {@link AttendanceDatabase}.</li>
 *   <li>Export and bind the {@link com.attendance.common.AttendanceService}.</li>
 *   <li>Stay alive until interrupted by the user.</li>
 * </ul>
 *
 * @author  Puku AI Assistant
 * @version 1.0.0
 */
public class AttendanceServer {

    private static final Logger LOG = Logger.getLogger(AttendanceServer.class.getName());

    private final int    port;
    private final String serverName;
    private Registry     registry;

    /**
     * Construct a new server.
     *
     * @param port       TCP port for the RMI registry.
     * @param serverName descriptive label used by clients.
     */
    public AttendanceServer(int port, String serverName) {
        this.port       = port;
        this.serverName = serverName;
    }

    /**
     * Starts the registry and binds the remote service. Throws on any RMI
     * failure so the caller can surface a useful error message.
     *
     * @throws Exception if the server cannot be started.
     */
    public void start() throws Exception {
        LOG.log(Level.INFO, "Starting RMI registry on port {0}", port);
        try {
            registry = LocateRegistry.createRegistry(port);
        } catch (Exception ex) {
            LOG.log(Level.WARNING,
                    "Could not create registry on port {0}; trying createRegistry(1099)",
                    port);
            registry = LocateRegistry.createRegistry(1099);
        }

        AttendanceDatabase database = new AttendanceDatabase();
        AttendanceServiceImpl service =
                new AttendanceServiceImpl(database, serverName);

        registry.rebind(AttendanceService.RMI_NAME, service);

        LOG.log(Level.INFO,
                "AttendanceService bound as '{0}' on registry port {1} ({2} started, uptime ping ready)",
                new Object[]{AttendanceService.RMI_NAME,
                             registry == null ? port : 1099, serverName});
        System.out.println("=================================================");
        System.out.println("  Distributed Attendance Management - RMI Server");
        System.out.println("-------------------------------------------------");
        System.out.println("  Server Name : " + serverName);
        System.out.println("  Registry On : " + port);
        System.out.println("  Binding    : " + AttendanceService.RMI_NAME);
        System.out.println("=================================================");
        System.out.println("Server is running. Press Ctrl+C to stop.");
    }

    /**
     * Block the main thread until {@link #stop()} is called.
     */
    public void waitForShutdown() {
        Object shutdownLock = new Object();
        synchronized (shutdownLock) {
            try {
                shutdownLock.wait();
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
            }
        }
    }

    /**
     * Unbind and exit gracefully. Currently unused (Ctrl+C terminates the
     * JVM cleanly).
     */
    public void stop() {
        try {
            if (registry != null) {
                registry.unbind(AttendanceService.RMI_NAME);
            }
        } catch (Exception ex) {
            LOG.log(Level.WARNING, "Error during shutdown", ex);
        }
    }
}
