package com.attendance.client;

import javax.swing.JOptionPane;

import java.net.InetAddress;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * {@code main} entry point for the client. Reads host/port from environment
 * variables and provides a GUI-based fallback when they are missing.
 *
 * <p>Environment variables:</p>
 * <ul>
 *   <li>{@code RMI_HOST} - registry host (default {@code localhost}).</li>
 *   <li>{@code RMI_PORT} - registry port (default {@code 1099}).</li>
 *   <li>{@code CLIENT_TAG} - the label stored on every record.</li>
 * </ul>
 *
 * @author  Puku AI Assistant
 * @version 1.0.0
 */
public final class ClientLauncher {

    private static final Logger LOG = Logger.getLogger(ClientLauncher.class.getName());

    private ClientLauncher() { /* utility class */ }

    /**
     * Program entry point.
     *
     * @param args ignored.
     */
    public static void main(String[] args) {
        String host = System.getenv().getOrDefault("RMI_HOST", "localhost");
        int    port = parsePort(System.getenv("RMI_PORT"), 1099);
        String tag  = System.getenv().getOrDefault("CLIENT_TAG",
                guessClientTag());

        try {
            if (host == null || host.isBlank()) {
                host = InetAddress.getLocalHost().getHostAddress();
            }
        } catch (Exception ignored) {
            host = "localhost";
        }

        AttendanceClient client = new AttendanceClient(host, port, tag);
        try {
            client.connect();
        } catch (Exception ex) {
            LOG.log(Level.WARNING,
                    "Initial connection failed; GUI will auto-retry on first action", ex);
        }

        AttendanceGUI gui = new AttendanceGUI(client, host, port, tag);

        client.setConnectionChangeListener(message -> {
            JOptionPane.showMessageDialog(null,
                    message,
                    "Connection Status",
                    JOptionPane.INFORMATION_MESSAGE);
        });

        gui.show();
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

    private static String guessClientTag() {
        String user = System.getProperty("user.name");
        return (user == null || user.isBlank()) ? "client" : ("client-" + user);
    }
}
