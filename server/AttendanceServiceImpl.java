package com.attendance.server;

import com.attendance.common.AttendanceService;
import com.attendance.common.AttendanceStatus;
import com.attendance.common.StudentAttendance;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.List;

/**
 * Thread-safe implementation of the {@link AttendanceService} remote
 * interface. Backed by an {@link AttendanceDatabase} instance that is shared
 * across the entire JVM (Feature 5).
 *
 * <p>The object is exported via {@link UnicastRemoteObject} so RMI can
 * dispatch incoming remote calls onto it. Each invocation runs on an RMI
 * worker thread, so the implementation must be reentrant - all mutable
 * state is delegated to {@link AttendanceDatabase}.</p>
 *
 * @author  Puku AI Assistant
 * @version 1.0.0
 */
public class AttendanceServiceImpl extends UnicastRemoteObject implements AttendanceService {

    private static final long serialVersionUID = 1L;

    private final AttendanceDatabase database;
    private final String             serverName;
    private final long               startTimeMillis;

    /**
     * Construct and export the service.
     *
     * @param database   shared, thread-safe data store.
     * @param serverName human-readable server name.
     * @throws RemoteException if RMI export fails.
     */
    public AttendanceServiceImpl(AttendanceDatabase database, String serverName)
            throws RemoteException {
        super();
        if (database == null) {
            throw new IllegalArgumentException("database cannot be null");
        }
        this.database        = database;
        this.serverName      = serverName;
        this.startTimeMillis = System.currentTimeMillis();
    }

    @Override
    public String markAttendance(String studentId,
                                 AttendanceStatus status,
                                 String recordedBy)
            throws RemoteException {
        return database.markAttendance(studentId, status, recordedBy);
    }

    @Override
    public StudentAttendance getAttendanceHistory(String studentId) throws RemoteException {
        return database.getAttendanceHistory(studentId);
    }

    @Override
    public double getAttendancePercentage(String studentId) throws RemoteException {
        return database.getAttendancePercentage(studentId);
    }

    @Override
    public List<StudentAttendance> getAllAttendanceRecords() throws RemoteException {
        return database.getAllAttendanceRecords();
    }

    @Override
    public long ping() throws RemoteException {
        return System.currentTimeMillis() - startTimeMillis;
    }

    @Override
    public String getServerName() throws RemoteException {
        return serverName;
    }
}
