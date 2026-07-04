package com.attendance.client;

import com.attendance.common.AttendanceService;
import com.attendance.common.AttendanceStatus;
import com.attendance.common.StudentAttendance;

import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * Thin RMI proxy used by the GUI. Encapsulates host/port lookups, registry
 * acquisition, and reconnection logic so the Swing layer can stay simple.
 *
 * <p>The stub is held in an {@link AtomicReference} and can be swapped with
 * {@link #reconnect()} without recreating the GUI.</p>
 *
 * @author  Puku AI Assistant
 * @version 1.0.0
 */
public class AttendanceClient {

    private final String           host;
    private final int              port;
    private final String           clientTag;
    private final AtomicReference<AttendanceService> stubRef =
            new AtomicReference<>();

    private Consumer<String> onConnectionChange = msg -> { };

    /**
     * Construct a client proxy.
     *
     * @param host      registry hostname (e.g. {@code localhost}).
     * @param port      registry port (e.g. {@code 1099}).
     * @param clientTag a label used when marking attendance.
     */
    public AttendanceClient(String host, int port, String clientTag) {
        this.host      = Objects.requireNonNull(host, "host");
        this.port      = port;
        this.clientTag = clientTag == null ? "anonymous-client" : clientTag;
    }

    /**
     * Registers a listener that is notified with a human-readable status
     * message whenever the underlying stub changes (connect/disconnect).
     *
     * @param listener callback (never {@code null}).
     */
    public void setConnectionChangeListener(Consumer<String> listener) {
        this.onConnectionChange = listener == null ? msg -> { } : listener;
    }

    /**
     * Establishes the initial connection.
     *
     * @throws Exception if the registry or binding cannot be reached.
     */
    public void connect() throws Exception {
        reconnect();
    }

    /**
     * Refreshes the stub. Safe to call whenever the GUI detects a dropped
     * connection (e.g. a RemoteException bubbles up).
     *
     * @throws Exception if the connection cannot be re-established.
     */
    public void reconnect() throws Exception {
        Registry registry = LocateRegistry.getRegistry(host, port);
        AttendanceService stub =
                (AttendanceService) registry.lookup(AttendanceService.RMI_NAME);
        stubRef.set(stub);
        onConnectionChange.accept(String.format(
                "Connected to %s (%s:%d)",
                stub.getServerName(), host, port));
    }

    /**
     * @return the underlying stub, or {@code null} if not connected.
     */
    public AttendanceService getStub() {
        return stubRef.get();
    }

    /**
     * @return {@code true} if the stub is currently bound.
     */
    public boolean isConnected() {
        return stubRef.get() != null;
    }

    /**
     * Mark attendance. Convenience wrapper around the remote call.
     */
    public String markAttendance(String studentId, AttendanceStatus status) throws Exception {
        AttendanceService stub = requireStub();
        return stub.markAttendance(studentId, status, clientTag);
    }

    /**
     * Fetch the immutable attendance history of a student.
     */
    public StudentAttendance getHistory(String studentId) throws Exception {
        return requireStub().getAttendanceHistory(studentId);
    }

    /**
     * Compute attendance percentage server-side.
     */
    public double getPercentage(String studentId) throws Exception {
        return requireStub().getAttendancePercentage(studentId);
    }

    /**
     * Fetch every tracked student from the server.
     */
    public List<StudentAttendance> getAllRecords() throws Exception {
        return requireStub().getAllAttendanceRecords();
    }

    /**
     * Run a remote ping and return the server uptime in milliseconds.
     */
    public long ping() throws Exception {
        return requireStub().ping();
    }

    /**
     * Disconnect (forget) the cached stub. Useful in test harnesses.
     */
    public void disconnect() {
        stubRef.set(null);
        onConnectionChange.accept("Disconnected");
    }

    private AttendanceService requireStub() throws Exception {
        AttendanceService stub = stubRef.get();
        if (stub == null) {
            throw new IllegalStateException(
                    "Not connected to server. Use File -> Reconnect first.");
        }
        return stub;
    }
}
