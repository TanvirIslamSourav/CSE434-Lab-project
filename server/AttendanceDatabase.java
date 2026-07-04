package com.attendance.server;

import com.attendance.common.AttendanceRecord;
import com.attendance.common.AttendanceStatus;
import com.attendance.common.StudentAttendance;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Server-side, thread-safe storage for attendance data (Feature 5).
 *
 * <p>Designed to be the single source of truth inside the JVM hosting the
 * RMI server. Internally it relies on a {@link ConcurrentHashMap} keyed by
 * student identifier, where each value is an {@link ArrayList} guarded by a
 * {@link ReentrantReadWriteLock}. This combination delivers:</p>
 *
 * <ul>
 *   <li>Concurrent reads without locking the entire data structure.</li>
 *   <li>Fine-grained per-student write locks for {@code markAttendance}.</li>
 *   <li>Snapshot semantics for {@code getAllAttendanceRecords} so clients
 *       never see a partially updated value.</li>
 * </ul>
 *
 * @author  Puku AI Assistant
 * @version 1.0.0
 */
public class AttendanceDatabase {

    /** Per-student storage. The list is guarded by its own {@code rwLock}. */
    private static final class StudentBucket {
        private final List<AttendanceRecord> records = new ArrayList<>();
        private final ReentrantReadWriteLock rwLock = new ReentrantReadWriteLock();
    }

    private final ConcurrentHashMap<String, StudentBucket> store = new ConcurrentHashMap<>();

    /**
     * Records an attendance event for the given student.
     *
     * <p>A new bucket is created atomically on first use, ensuring that
     * concurrent first-touchers cannot corrupt the map. The write lock then
     * serializes updates for that single student only.</p>
     *
     * @param studentId  student identifier (never blank).
     * @param status     attendance status (never {@code null}).
     * @param recordedBy identifier of the recorder (may be {@code null}).
     * @return confirmation message.
     */
    public String markAttendance(String studentId,
                                 AttendanceStatus status,
                                 String recordedBy) {
        if (studentId == null || studentId.trim().isEmpty()) {
            throw new IllegalArgumentException("Student ID cannot be blank");
        }
        if (status == null) {
            throw new IllegalArgumentException("Attendance status cannot be null");
        }

        StudentBucket bucket = store.computeIfAbsent(studentId, k -> new StudentBucket());
        AttendanceRecord record = new AttendanceRecord(status, recordedBy);

        bucket.rwLock.writeLock().lock();
        try {
            bucket.records.add(record);
        } finally {
            bucket.rwLock.writeLock().unlock();
        }

        return String.format(
                "Recorded %s for student %s at %s",
                status.getDisplayName(),
                studentId,
                record.getTimestamp());
    }

    /**
     * Returns an immutable snapshot of one student's records. Returns an
     * empty snapshot (never {@code null}) for unknown students.
     *
     * @param studentId student identifier.
     * @return snapshot.
     */
    public StudentAttendance getAttendanceHistory(String studentId) {
        StudentBucket bucket = store.get(studentId);
        if (bucket == null) {
            return new StudentAttendance(studentId, Collections.emptyList());
        }

        bucket.rwLock.readLock().lock();
        try {
            return new StudentAttendance(studentId, bucket.records);
        } finally {
            bucket.rwLock.readLock().unlock();
        }
    }

    /**
     * Calculates attendance percentage for one student.
     *
     * @param studentId student identifier.
     * @return percentage {@code [0.0, 100.0]} (0.0 if unknown).
     */
    public double getAttendancePercentage(String studentId) {
        return getAttendanceHistory(studentId).getAttendancePercentage();
    }

    /**
     * Returns an immutable snapshot of every student tracked by the system.
     * The returned list is safe to send over RMI.
     *
     * @return snapshot of all students.
     */
    public List<StudentAttendance> getAllAttendanceRecords() {
        List<StudentAttendance> snapshot = new ArrayList<>(store.size());
        store.forEach((id, bucket) -> {
            bucket.rwLock.readLock().lock();
            try {
                snapshot.add(new StudentAttendance(id, bucket.records));
            } finally {
                bucket.rwLock.readLock().unlock();
            }
        });
        return Collections.unmodifiableList(snapshot);
    }

    /**
     * @return count of tracked students.
     */
    public int studentCount() {
        return store.size();
    }
}
