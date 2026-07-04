package com.attendance.server;

import java.util.logging.ConsoleHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * {@code main} entry point for the server. Reads the registry port from the
 * {@code RMI_PORT} environment variable (falling back to
 * {@value #DEFAULT_PORT}) and the descriptive name from
 * {@code SERVER_NAME} (default {@value #DEFAULT_NAME}).
 *
 * @author  Puku AI Assistant
 * @version 1.0.0
 */
public final class ServerLauncher {

    private static final int    DEFAULT_PORT = 1099;
    private static final String DEFAULT_NAME = "University Attendance Server";

    private ServerLauncher() { /* utility class */ }

    /**
     * Program entry point.
     *
     * @param args unused command-line arguments.
     */
    public static void main(String[] args) {
        configureLogging();

        int    port       = parsePort(System.getenv("RMI_PORT"), DEFAULT_PORT);
        String serverName = System.getenv().getOrDefault("SERVER_NAME", DEFAULT_NAME);

        AttendanceServer server = new AttendanceServer(port, serverName);
        try {
            server.start();
            // Keep the JVM alive. RMI threads are non-daemon.
            server.waitForShutdown();
        } catch (Exception ex) {
            Logger.getLogger(ServerLauncher.class.getName())
                  .log(Level.SEVERE, "Server failed to start", ex);
            System.err.println("ERROR: " + ex.getMessage());
            System.exit(1);
        }
    }

    private static int parsePort(String envPort, int fallback) {
        if (envPort == null || envPort.isBlank()) {
            return fallback;
        }
        try {
            int parsed = Integer.parseInt(envPort.trim());
            return (parsed > 0 && parsed < 65536) ? parsed : fallback;
        } catch (NumberFormatException nfe) {
            return fallback;
        }
    }

    private static void configureLogging() {
        Logger root = Logger.getLogger("");
        root.setLevel(Level.INFO);
        for (java.util.logging.Handler h : root.getHandlers()) {
            root.removeHandler(h);
        }
        ConsoleHandler ch = new ConsoleHandler();
        ch.setLevel(Level.INFO);
        ch.setFormatter(new SimpleFormatter());
        root.addHandler(ch);
    }
}
