package com.attendance.common;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

/**
 * RMI remote interface exposed by the attendance server.
 *
 * <p>Every method declares {@link RemoteException} so RMI can signal network
 * or server-side failures to the calling client. Implementations must be
 * thread-safe because RMI may dispatch concurrent calls on different threads
 * from the server's thread pool.</p>
 *
 * @author  Puku AI Assistant
 * @version 1.0.0
 */
public interface AttendanceService extends Remote {

    /** Well-known RMI binding name. */
    String RMI_NAME = "AttendanceService";

    // ------------------------------------------------------------------
    //  Feature 1 - mark attendance
    // ------------------------------------------------------------------

    /**
     * Records an attendance event for the given student, creating the
     * student's record on first use.
     *
     * @param studentId  unique identifier of the student (never blank).
     * @param status     {@link AttendanceStatus#PRESENT} or
     *                   {@link AttendanceStatus#ABSENT}.
     * @param recordedBy identifier of the faculty/client recording it.
     * @return a textual confirmation message.
     * @throws RemoteException       if the RMI call fails.
     * @throws IllegalArgumentException if the studentId is blank.
     */
    String markAttendance(String studentId,
                          AttendanceStatus status,
                          String recordedBy)
            throws RemoteException, IllegalArgumentException;

    // ------------------------------------------------------------------
    //  Feature 2 - retrieve history
    // ------------------------------------------------------------------

    /**
     * Returns the immutable attendance history of one student. An empty
     * snapshot is returned when the student is unknown.
     *
     * @param studentId unique student identifier.
     * @return a snapshot of the student's records.
     * @throws RemoteException if the RMI call fails.
     */
    StudentAttendance getAttendanceHistory(String studentId) throws RemoteException;

    // ------------------------------------------------------------------
    //  Feature 3 - attendance percentage
    // ------------------------------------------------------------------

    /**
     * Computes the attendance percentage for a single student.
     *
     * @param studentId unique student identifier.
     * @return percentage in the range {@code [0.0, 100.0]}.
     * @throws RemoteException if the RMI call fails.
     */
    double getAttendancePercentage(String studentId) throws RemoteException;

    // ------------------------------------------------------------------
    //  Feature 4 - view all records
    // ------------------------------------------------------------------

    /**
     * Returns a snapshot of every student currently tracked by the system.
     *
     * @return immutable list of student snapshots.
     * @throws RemoteException if the RMI call fails.
     */
    List<StudentAttendance> getAllAttendanceRecords() throws RemoteException;

    // ------------------------------------------------------------------
    //  Diagnostics / liveness
    // ------------------------------------------------------------------

    /**
     * Lightweight liveness probe. Returns the server uptime in milliseconds.
     *
     * @return milliseconds elapsed since the server started.
     * @throws RemoteException if the RMI call fails.
     */
    long ping() throws RemoteException;

    /**
     * Returns the configured name of the server - useful for the GUI's
     * status line.
     *
     * @return human-readable server name.
     * @throws RemoteException if the RMI call fails.
     */
    String getServerName() throws RemoteException;
}
