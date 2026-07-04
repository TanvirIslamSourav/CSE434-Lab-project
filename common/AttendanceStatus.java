package com.attendance.common;

import java.io.Serializable;

/**
 * Enumeration representing the possible attendance statuses for a student.
 *
 * <p>This enum is used across the entire distributed system and therefore
 * must be {@link Serializable} so that RMI can marshal instances between
 * the server and remote clients.</p>
 *
 * @author  Puku AI Assistant
 * @version 1.0.0
 */
public enum AttendanceStatus implements Serializable {

    /** The student was present for the lecture/session. */
    PRESENT("Present"),

    /** The student was absent for the lecture/session. */
    ABSENT("Absent");

    private static final long serialVersionUID = 1L;

    private final String displayName;

    /**
     * Construct an attendance status with a human-readable display name.
     *
     * @param displayName friendly name used by the GUI layer.
     */
    AttendanceStatus(String displayName) {
        this.displayName = displayName;
    }

    /**
     * Returns the friendly display name.
     *
     * @return the display name (never {@code null}).
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Parses a string into an {@link AttendanceStatus}.
     *
     * <p>Accepts case-insensitive values such as &quot;P&quot;, &quot;Present&quot;,
     * &quot;A&quot; or &quot;Absent&quot;. Throws an {@link IllegalArgumentException}
     * if the value cannot be resolved.</p>
     *
     * @param raw raw user input.
     * @return the matching status.
     * @throws IllegalArgumentException if the input cannot be parsed.
     */
    public static AttendanceStatus fromString(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("Attendance status cannot be null");
        }
        String normalized = raw.trim().toUpperCase();
        switch (normalized) {
            case "P":
            case "PRESENT":
                return PRESENT;
            case "A":
            case "ABSENT":
                return ABSENT;
            default:
                throw new IllegalArgumentException(
                        "Unknown attendance status: '" + raw + "'. Use Present/Absent.");
        }
    }
}
