package com.attendance.common;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Holds every attendance record for a single student.
 *
 * <p>This class is the persistent per-student view returned to remote clients.
 * Because it traverses the network it implements {@link Serializable} and all
 * of its state is final or defensively copied.</p>
 *
 * <p>Thread-safety is provided by the enclosing
 * {@link AttendanceDatabase}; individual {@code StudentAttendance} instances
 * are immutable snapshots.</p>
 *
 * @author  Puku AI Assistant
 * @version 1.0.0
 */
public final class StudentAttendance implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String              studentId;
    private final List<AttendanceRecord> records;

    /**
     * Construct a new snapshot for the given student. A defensive copy of
     * {@code records} is made.
     *
     * @param studentId unique identifier of the student.
     * @param records   chronological list of attendance records.
     */
    public StudentAttendance(String studentId, List<AttendanceRecord> records) {
        this.studentId = Objects.requireNonNull(studentId, "studentId");
        if (studentId.trim().isEmpty()) {
            throw new IllegalArgumentException("studentId cannot be empty");
        }
        this.records = records == null
                ? new ArrayList<>()
                : new ArrayList<>(records);
    }

    /**
     * @return the unique student identifier.
     */
    public String getStudentId() {
        return studentId;
    }

    /**
     * @return an unmodifiable view of the attendance history.
     */
    public List<AttendanceRecord> getRecords() {
        return Collections.unmodifiableList(records);
    }

    /**
     * @return number of Present records.
     */
    public long getPresentCount() {
        return records.stream()
                .filter(r -> r.getStatus() == AttendanceStatus.PRESENT)
                .count();
    }

    /**
     * @return number of Absent records.
     */
    public long getAbsentCount() {
        return records.stream()
                .filter(r -> r.getStatus() == AttendanceStatus.ABSENT)
                .count();
    }

    /**
     * @return total number of attendance events recorded for the student.
     */
    public long getTotalCount() {
        return records.size();
    }

    /**
     * Calculates the attendance percentage. When no records exist the result
     * is {@code 0.0} (avoids division-by-zero).
     *
     * @return attendance percentage in the range {@code [0.0, 100.0]}.
     */
    public double getAttendancePercentage() {
        long total = getTotalCount();
        if (total == 0) {
            return 0.0;
        }
        return (getPresentCount() * 100.0) / total;
    }

    @Override
    public String toString() {
        return String.format(
                "StudentAttendance{id='%s', present=%d, absent=%d, %%=%.2f}",
                studentId, getPresentCount(), getAbsentCount(),
                getAttendancePercentage());
    }
}
