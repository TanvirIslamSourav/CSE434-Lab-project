package com.attendance.common;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Immutable value object representing a single attendance event for a student.
 *
 * <p>An {@code AttendanceRecord} captures the status (Present/Absent) and the
 * timestamp at which it was recorded. Instances are RMI-safe because they
 * implement {@link Serializable}.</p>
 *
 * @author  Puku AI Assistant
 * @version 1.0.0
 */
public final class AttendanceRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final AttendanceStatus status;
    private final LocalDateTime    timestamp;
    private final String           recordedBy;

    /**
     * Creates a new record. The current local time is used as the timestamp.
     *
     * @param status     attendance status, must not be {@code null}.
     * @param recordedBy identifier of the faculty/client that recorded it.
     */
    public AttendanceRecord(AttendanceStatus status, String recordedBy) {
        this(status, LocalDateTime.now(), recordedBy);
    }

    /**
     * Creates a new record with an explicit timestamp. Useful for tests and
     * when loading historical data.
     *
     * @param status     attendance status, must not be {@code null}.
     * @param timestamp  point in time, must not be {@code null}.
     * @param recordedBy identifier of the recorder (can be {@code null}).
     */
    public AttendanceRecord(AttendanceStatus status,
                            LocalDateTime    timestamp,
                            String           recordedBy) {
        this.status     = Objects.requireNonNull(status, "status");
        this.timestamp  = Objects.requireNonNull(timestamp, "timestamp");
        this.recordedBy = recordedBy;
    }

    /**
     * @return the attendance status.
     */
    public AttendanceStatus getStatus() {
        return status;
    }

    /**
     * @return the moment when the record was created.
     */
    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    /**
     * @return the identifier of the client/faculty that recorded this event
     *         (may be {@code null}).
     */
    public String getRecordedBy() {
        return recordedBy;
    }

    @Override
    public String toString() {
        return String.format("[%s] %s by %s",
                timestamp.format(FORMATTER),
                status.getDisplayName(),
                recordedBy == null ? "system" : recordedBy);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AttendanceRecord)) return false;
        AttendanceRecord that = (AttendanceRecord) o;
        return status == that.status
                && Objects.equals(timestamp, that.timestamp)
                && Objects.equals(recordedBy, that.recordedBy);
    }

    @Override
    public int hashCode() {
        return Objects.hash(status, timestamp, recordedBy);
    }
}
