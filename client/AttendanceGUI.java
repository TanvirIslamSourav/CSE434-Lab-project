package com.attendance.client;

import com.attendance.common.AttendanceRecord;
import com.attendance.common.AttendanceStatus;
import com.attendance.common.StudentAttendance;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.TitledBorder;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Swing GUI for the distributed attendance client.
 *
 * <p>Lays out every required widget (Student ID, Present/Absent buttons,
 * History, Percentage, View All, output area, status bar, connection
 * indicator) in a professional {@link GridBagLayout}. All remote calls
 * are dispatched on a background {@link ExecutorService} so the EDT is
 * never blocked.</p>
 *
 * @author  Puku AI Assistant
 * @version 1.0.0
 */
public class AttendanceGUI {

    // ---------------- Look & feel -------------------------------------------------

    private static final Color COLOR_PRESENT     = new Color(40, 167, 69);
    private static final Color COLOR_ABSENT      = new Color(220, 53, 69);
    private static final Color COLOR_SECONDARY   = new Color(108, 117, 125);
    private static final Color COLOR_INFO        = new Color(23, 162, 184);
    private static final Color COLOR_PRIMARY     = new Color(0, 123, 255);
    private static final Color COLOR_BG          = new Color(245, 247, 250);
    private static final Font  FONT_TITLE        =
            new Font("Segoe UI", Font.BOLD, 20);
    private static final Font  FONT_LABEL        =
            new Font("Segoe UI", Font.BOLD, 13);
    private static final Font  FONT_BUTTON       =
            new Font("Segoe UI", Font.BOLD, 13);
    private static final Font  FONT_OUTPUT       =
            new Font("Consolas", Font.PLAIN, 13);
    private static final Font  FONT_STATUS       =
            new Font("Segoe UI", Font.PLAIN, 12);

    // ---------------- Model ------------------------------------------------------

    private final AttendanceClient client;
    private final String           host;
    private final int              port;
    private final String           clientTag;
    private final ExecutorService  executor = Executors.newFixedThreadPool(2,
            r -> {
                Thread t = new Thread(r, "attendance-rmi-worker");
                t.setDaemon(true);
                return t;
            });

    private JFrame      frame;
    private JTextField  studentIdField;
    private JLabel      statusLabel;
    private JLabel      connectionLabel;
    private JTextArea   outputArea;
    private JButton     presentButton;
    private JButton     absentButton;
    private JButton     historyButton;
    private JButton     percentageButton;
    private JButton     viewAllButton;
    private JButton     reconnectButton;

    /**
     * @param client    configured RMI proxy.
     * @param host      registry hostname (for display).
     * @param port      registry port (for display).
     * @param clientTag tag stored on every record (e.g. faculty name).
     */
    public AttendanceGUI(AttendanceClient client, String host, int port,
                         String clientTag) {
        this.client    = client;
        this.host      = host;
        this.port      = port;
        this.clientTag = clientTag;
    }

    /**
     * Builds the frame and shows it on the EDT. Must be called on the EDT.
     */
    public void show() {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                /* use default L&F */
            }
            buildFrame();
            frame.setVisible(true);
            setStatus("Ready. Click 'Reconnect' to talk to the server.");
        });
    }

    // ------------------------------------------------------------------ builders

    private void buildFrame() {
        frame = new JFrame("Distributed Attendance Management - " + clientTag);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(960, 640);
        frame.setMinimumSize(new Dimension(800, 560));
        frame.setLocationRelativeTo(null);
        frame.getContentPane().setBackground(COLOR_BG);
        frame.setLayout(new BorderLayout(10, 10));

        frame.add(buildHeaderPanel(), BorderLayout.NORTH);
        frame.add(buildCenterPanel(),  BorderLayout.CENTER);
        frame.add(buildStatusBar(),    BorderLayout.SOUTH);
    }

    private JPanel buildHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(COLOR_PRIMARY);
        header.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));

        JLabel title = new JLabel("Distributed Attendance Management System");
        title.setFont(FONT_TITLE);
        title.setForeground(Color.WHITE);

        JLabel subtitle = new JLabel(
                "Java RMI  -  Multithreaded Server  -  Real-time Shared Data");
        subtitle.setFont(FONT_LABEL);
        subtitle.setForeground(new Color(220, 230, 245));

        JPanel textHolder = new JPanel(new GridLayout(2, 1));
        textHolder.setOpaque(false);
        textHolder.add(title);
        textHolder.add(subtitle);

        header.add(textHolder, BorderLayout.WEST);
        return header;
    }

    private JPanel buildCenterPanel() {
        JPanel center = new JPanel(new BorderLayout(10, 10));
        center.setBackground(COLOR_BG);
        center.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        center.add(buildControlPanel(), BorderLayout.NORTH);
        center.add(buildOutputPanel(),  BorderLayout.CENTER);

        return center;
    }

    private JPanel buildControlPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(new TitledBorder(
                BorderFactory.createLineBorder(new Color(220, 225, 232), 1),
                " Student & Attendance Controls ",
                TitledBorder.LEFT,
                TitledBorder.TOP,
                FONT_LABEL,
                new Color(60, 72, 90)));

        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(8, 8, 8, 8);
        g.anchor = GridBagConstraints.WEST;
        g.fill   = GridBagConstraints.HORIZONTAL;

        // Row 0 - Student ID label + text field
        JLabel idLabel = new JLabel("Student ID:");
        idLabel.setFont(FONT_LABEL);
        g.gridx = 0; g.gridy = 0; g.weightx = 0;
        panel.add(idLabel, g);

        studentIdField = new JTextField(15);
        studentIdField.setFont(new Font("Consolas", Font.PLAIN, 14));
        studentIdField.setToolTipText("Enter the unique Student ID");
        g.gridx = 1; g.gridy = 0; g.weightx = 1;
        panel.add(studentIdField, g);

        // Row 1 - Action buttons
        presentButton    = makeButton("Mark PRESENT",  COLOR_PRESENT,   Color.WHITE);
        absentButton     = makeButton("Mark ABSENT",   COLOR_ABSENT,    Color.WHITE);
        historyButton    = makeButton("View History",  COLOR_INFO,       Color.WHITE);
        percentageButton = makeButton("Percentage",    COLOR_PRIMARY,    Color.WHITE);
        viewAllButton    = makeButton("View ALL",      COLOR_SECONDARY,  Color.WHITE);
        reconnectButton  = makeButton("Reconnect",     new Color(52, 58, 64), Color.WHITE);

        // Wire actions (lambdas keep the binding explicit)
        presentButton.addActionListener(e -> runWithGuard(
                () -> doMarkAttendance(AttendanceStatus.PRESENT)));
        absentButton.addActionListener(e -> runWithGuard(
                () -> doMarkAttendance(AttendanceStatus.ABSENT)));
        historyButton.addActionListener(e -> runWithGuard(this::doViewHistory));
        percentageButton.addActionListener(e -> runWithGuard(this::doViewPercentage));
        viewAllButton.addActionListener(e -> runWithGuard(this::doViewAllRecords));
        reconnectButton.addActionListener(e -> runWithGuard(this::doReconnect));

        JPanel buttonRow = new JPanel(new GridLayout(2, 3, 8, 8));
        buttonRow.setOpaque(false);
        buttonRow.add(presentButton);
        buttonRow.add(absentButton);
        buttonRow.add(historyButton);
        buttonRow.add(percentageButton);
        buttonRow.add(viewAllButton);
        buttonRow.add(reconnectButton);

        g.gridx = 0; g.gridy = 1; g.gridwidth = 2; g.weightx = 1;
        panel.add(buttonRow, g);

        return panel;
    }

    private JPanel buildOutputPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(new TitledBorder(
                BorderFactory.createLineBorder(new Color(220, 225, 232), 1),
                " Server Response ",
                TitledBorder.LEFT,
                TitledBorder.TOP,
                FONT_LABEL,
                new Color(60, 72, 90)));

        outputArea = new JTextArea();
        outputArea.setEditable(false);
        outputArea.setLineWrap(true);
        outputArea.setWrapStyleWord(true);
        outputArea.setFont(FONT_OUTPUT);
        outputArea.setBackground(new Color(252, 253, 255));

        JScrollPane scroll = new JScrollPane(outputArea);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(new Color(233, 236, 240));
        bar.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));

        statusLabel = new JLabel("Ready.", SwingConstants.LEFT);
        statusLabel.setFont(FONT_STATUS);

        connectionLabel = new JLabel(
                "Disconnected  -  Registry " + host + ":" + port,
                SwingConstants.RIGHT);
        connectionLabel.setFont(FONT_STATUS);
        connectionLabel.setForeground(new Color(180, 60, 60));

        bar.add(statusLabel,     BorderLayout.WEST);
        bar.add(connectionLabel, BorderLayout.EAST);
        return bar;
    }

    private JButton makeButton(String text, Color bg, Color fg) {
        JButton b = new JButton(text);
        b.setFont(FONT_BUTTON);
        b.setBackground(bg);
        b.setForeground(fg);
        b.setFocusPainted(false);
        b.setOpaque(true);
        b.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        b.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        return b;
    }

    // ------------------------------------------------------------------ actions

    private void doMarkAttendance(AttendanceStatus status) throws Exception {
        String id = requireStudentId();
        if (id == null) return;
        String response = client.markAttendance(id, status);
        appendOutput(String.format(
                "[%s] %s -> %s%n%s%n",
                new SimpleDateFormat("HH:mm:ss").format(new Date()),
                status.getDisplayName().toUpperCase(),
                id,
                response));
        setStatus("Recorded " + status.getDisplayName() + " for " + id);
    }

    private void doViewHistory() throws Exception {
        String id = requireStudentId();
        if (id == null) return;
        StudentAttendance sa = client.getHistory(id);
        StringBuilder sb = new StringBuilder();
        sb.append("---- Attendance History for ").append(id).append(" ----\n");
        if (sa.getRecords().isEmpty()) {
            sb.append("No records on server yet.\n");
        } else {
            for (AttendanceRecord r : sa.getRecords()) {
                sb.append("  ").append(r.toString()).append('\n');
            }
            sb.append(String.format(
                    "Present: %d | Absent: %d | Total: %d | %%: %.2f%%%n",
                    sa.getPresentCount(), sa.getAbsentCount(),
                    sa.getTotalCount(), sa.getAttendancePercentage()));
        }
        appendOutput(sb.toString());
        setStatus("History retrieved for " + id);
    }

    private void doViewPercentage() throws Exception {
        String id = requireStudentId();
        if (id == null) return;
        double pct = client.getPercentage(id);
        StudentAttendance sa = client.getHistory(id);
        String body = String.format(
                "Student %s%n  Present : %d%n  Absent  : %d%n  Total   : %d%n  %%       : %.2f%%",
                id,
                sa.getPresentCount(),
                sa.getAbsentCount(),
                sa.getTotalCount(),
                pct);
        appendOutput(body + "\n");
        setStatus(String.format("Percentage for %s = %.2f%%", id, pct));
    }

    private void doViewAllRecords() throws Exception {
        List<StudentAttendance> all = client.getAllRecords();
        if (all.isEmpty()) {
            appendOutput("No students tracked yet.\n");
            setStatus("Server has no student records.");
            return;
        }
        StringBuilder sb = new StringBuilder("==== ALL STUDENT ATTENDANCE ====\n");
        for (StudentAttendance sa : all) {
            sb.append(String.format(
                    "ID=%s  Present=%d  Absent=%d  Total=%d  %%=%.2f%n",
                    sa.getStudentId(),
                    sa.getPresentCount(),
                    sa.getAbsentCount(),
                    sa.getTotalCount(),
                    sa.getAttendancePercentage()));
            if (!sa.getRecords().isEmpty()) {
                sb.append("    History:\n");
                for (AttendanceRecord r : sa.getRecords()) {
                    sb.append("      - ").append(r.toString()).append('\n');
                }
            }
        }
        appendOutput(sb.toString());
        setStatus("Loaded records for " + all.size() + " student(s).");
    }

    private void doReconnect() throws Exception {
        client.reconnect();
        setStatus("Connection refreshed successfully.");
    }

    // ------------------------------------------------------------------ helpers

    private String requireStudentId() {
        String raw = studentIdField.getText();
        if (raw == null) raw = "";
        String id = raw.trim();
        if (id.isEmpty()) {
            JOptionPane.showMessageDialog(frame,
                    "Please enter a Student ID first.",
                    "Missing Student ID",
                    JOptionPane.WARNING_MESSAGE);
            setStatus("Student ID is required.");
            return null;
        }
        return id;
    }

    /** Functional interface so the lambdas above can throw checked exceptions. */
    @FunctionalInterface
    private interface CheckedAction { void run() throws Exception; }

    private void runWithGuard(CheckedAction action) {
        if (!client.isConnected()) {
            try {
                client.reconnect();
            } catch (Exception ex) {
                showError("Unable to connect to the server.", ex);
                setStatus("Connection failed.");
                return;
            }
        }
        executor.submit(() -> {
            try {
                action.run();
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    showError("Operation failed. The server may be unavailable.", ex);
                    setStatus("Error: " + ex.getMessage());
                });
            }
        });
    }

    private void showError(String message, Exception ex) {
        String details = ex.getMessage() == null ? ex.toString() : ex.getMessage();
        JOptionPane.showMessageDialog(frame,
                message + "\n\nDetails: " + details,
                "Error",
                JOptionPane.ERROR_MESSAGE);
    }

    private void appendOutput(String text) {
        SwingUtilities.invokeLater(() -> {
            outputArea.append(text);
            outputArea.setCaretPosition(outputArea.getDocument().getLength());
        });
    }

    private void setStatus(String text) {
        SwingUtilities.invokeLater(() -> statusLabel.setText(text));
    }
}
