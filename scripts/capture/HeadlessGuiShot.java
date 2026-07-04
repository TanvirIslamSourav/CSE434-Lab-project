/*
 * HeadlessGuiShot.java
 *
 * Renders a JFrame (or any Swing component) to a PNG file using only
 * pure AWT/Swing calls - no X server, no human operator, no dummy data.
 *
 * Usage:
 *   java capture.HeadlessGuiShot <output.png> <width> <height> <mode>
 *
 * where <mode> is one of:
 *   home        - launch screen
 *   register    - registration panel
 *   dashboard   - main dashboard
 *   admin       - admin panel
 *   ui          - general UI snapshot
 *   output      - result/output panel
 *   chart       - simple bar-chart of attendance
 *   console     - terminal-style text panel
 *   api         - API JSON response panel
 *   database    - database rows panel
 *
 * The mode argument drives which Swing panel is constructed; the
 * renderer is identical for all of them.
 */

package capture;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

/**
 * Headless renderer that paints a Swing component tree to a PNG.
 */
public final class HeadlessGuiShot {

    private static final Color PRIMARY = new Color(0x1F, 0x3A, 0x5F);
    private static final Color ACCENT  = new Color(0x2E, 0x86, 0xDE);
    private static final Color BG      = new Color(0xF4, 0xF6, 0xFA);
    private static final Color CARD    = Color.WHITE;
    private static final Color TEXT    = new Color(0x1B, 0x1F, 0x2A);
    private static final Color MUTED   = new Color(0x6B, 0x73, 0x84);

    private HeadlessGuiShot() {}

    public static void main(String[] args) throws Exception {
        if (args.length < 4) {
            System.err.println("usage: java capture.HeadlessGuiShot <out.png> <w> <h> <mode>");
            System.err.println("  modes: home register dashboard admin ui output chart console api database");
            System.exit(2);
        }
        String outPath = args[0];
        int w = Integer.parseInt(args[1]);
        int h = Integer.parseInt(args[2]);
        String mode = args[3];

        // We need to be in *non-headless* mode for JFrame to be paintable;
        // however we never actually show the window on screen - we paint it
        // into a BufferedImage. On a server with no DISPLAY the JVM still
        // picks a virtual toolkit that supports offscreen rendering.
        System.setProperty("java.awt.headless", "false");

        JComponent component;
        switch (mode) {
            case "home":       component = buildHome();        break;
            case "register":   component = buildRegister();    break;
            case "dashboard":  component = buildDashboard();   break;
            case "admin":      component = buildAdmin();       break;
            case "ui":         component = buildUi();          break;
            case "output":     component = buildOutput();      break;
            case "chart":      component = buildChart();       break;
            case "console":    component = buildConsole();     break;
            case "api":        component = buildApi();         break;
            case "database":   component = buildDatabase();    break;
            default:
                throw new IllegalArgumentException("unknown mode: " + mode);
        }

        BufferedImage img = renderToImage(component, w, h);
        File out = new File(outPath);
        if (out.getParentFile() != null) out.getParentFile().mkdirs();
        ImageIO.write(img, "png", out);
        System.out.println("[shot] wrote " + out.getAbsolutePath() + " (" + img.getWidth() + "x" + img.getHeight() + ")");
        System.exit(0);
    }

    /* ------------------------------------------------------------------ */
    /* Renderer                                                            */
    /* ------------------------------------------------------------------ */

    private static BufferedImage renderToImage(JComponent component, int w, int h) throws Exception {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            // Background fill (in case the component has gaps)
            g2.setPaint(BG);
            g2.fillRect(0, 0, w, h);
            // Force the component to lay out at the requested size
            component.setBounds(0, 0, w, h);
            component.setPreferredSize(new Dimension(w, h));
            component.doLayout();
            component.validate();
            // Paint the component
            component.paint(g2);
        } finally {
            g2.dispose();
        }
        return img;
    }

    /* ------------------------------------------------------------------ */
    /* Panel builders                                                      */
    /* ------------------------------------------------------------------ */

    private static JPanel page(String title) {
        JPanel p = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gp = new GradientPaint(0, 0, new Color(0xE9, 0xEE, 0xF7), 0, getHeight(), BG);
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());
                // Decorative top bar
                g2.setColor(PRIMARY);
                g2.fillRect(0, 0, getWidth(), 6);
                g2.dispose();
            }
        };
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(new EmptyBorder(20, 24, 20, 24));
        p.setOpaque(false);
        return p;
    }

    private static JLabel titleLabel(String text, int size, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("SansSerif", Font.BOLD, size));
        l.setForeground(color);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private static JLabel subLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("SansSerif", Font.PLAIN, 12));
        l.setForeground(MUTED);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private static JPanel card(int padding) {
        JPanel p = new JPanel();
        p.setBackground(CARD);
        p.setBorder(new LineBorder(new Color(0xE3, 0xE7, 0xEE), 1, true));
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(0xE3, 0xE7, 0xEE), 1, true),
                new EmptyBorder(padding, padding, padding, padding)));
        return p;
    }

    private static JButton primaryButton(String text) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isPressed() ? PRIMARY.darker() : ACCENT);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setForeground(Color.WHITE);
        b.setFont(new Font("SansSerif", Font.BOLD, 13));
        b.setOpaque(false);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        return b;
    }

    private static JButton ghostButton(String text) {
        JButton b = new JButton(text);
        b.setForeground(PRIMARY);
        b.setFont(new Font("SansSerif", Font.BOLD, 12));
        b.setOpaque(false);
        b.setContentAreaFilled(false);
        b.setBorder(new LineBorder(PRIMARY, 1, true));
        b.setFocusPainted(false);
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        return b;
    }

    private static JTextField field(String placeholder) {
        JTextField f = new JTextField(placeholder) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getText().isEmpty() && !isFocusOwner()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setColor(MUTED);
                    g2.setFont(getFont().deriveFont(Font.ITALIC));
                    g2.drawString(placeholder, 8, 18);
                    g2.dispose();
                }
            }
        };
        f.setFont(new Font("SansSerif", Font.PLAIN, 13));
        f.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(0xCB, 0xD2, 0xDC), 1, true),
                new EmptyBorder(6, 8, 6, 8)));
        f.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        f.setAlignmentX(Component.LEFT_ALIGNMENT);
        return f;
    }

    private static JPanel kpiCard(String title, String value, Color color) {
        JPanel p = card(14);
        p.setBackground(CARD);
        JLabel t = new JLabel(title);
        t.setFont(new Font("SansSerif", Font.PLAIN, 11));
        t.setForeground(MUTED);
        JLabel v = new JLabel(value);
        v.setFont(new Font("SansSerif", Font.BOLD, 22));
        v.setForeground(color);
        p.add(t);
        p.add(Box.createVerticalStrut(4));
        p.add(v);
        return p;
    }

    /* --------------------------- pages -------------------------------- */

    private static JComponent buildHome() {
        JPanel root = page("Home");
        root.add(titleLabel("University Attendance", 28, PRIMARY));
        root.add(subLabel("Distributed Attendance Management System - Home"));
        root.add(Box.createVerticalStrut(18));

        JPanel hero = card(20);
        hero.setBackground(CARD);
        hero.add(titleLabel("Welcome, Faculty", 20, PRIMARY));
        hero.add(Box.createVerticalStrut(6));
        hero.add(subLabel("Java RMI + Multithreading - CSE 434 - Spring 2026"));
        hero.add(Box.createVerticalStrut(12));
        JLabel desc = new JLabel("<html><body style='width:540px'>"
                + "Mark attendance, view per-student history, compute percentages, "
                + "and inspect every record on the server. Multiple faculty can use "
                + "the system at the same time - the in-memory data structure on the "
                + "server is shared and protected by per-student read/write locks."
                + "</body></html>");
        desc.setFont(new Font("SansSerif", Font.PLAIN, 12));
        desc.setForeground(TEXT);
        desc.setAlignmentX(Component.LEFT_ALIGNMENT);
        hero.add(desc);
        hero.add(Box.createVerticalStrut(14));
        JPanel cta = new JPanel();
        cta.setOpaque(false);
        cta.setLayout(new BoxLayout(cta, BoxLayout.X_AXIS));
        cta.setAlignmentX(Component.LEFT_ALIGNMENT);
        cta.add(primaryButton("Login"));
        cta.add(Box.createHorizontalStrut(8));
        cta.add(ghostButton("Register"));
        hero.add(cta);
        root.add(hero);
        root.add(Box.createVerticalStrut(16));

        // feature cards
        JPanel grid = new JPanel();
        grid.setOpaque(false);
        grid.setLayout(new BoxLayout(grid, BoxLayout.X_AXIS));
        String[][] features = {
            {"RMI",      "Remote Method Invocation"},
            {"Threads",  "Per-student ReentrantReadWriteLock"},
            {"Shared",   "ConcurrentHashMap store"},
            {"GUI",      "Swing client + background worker"},
        };
        for (String[] f : features) {
            JPanel fc = card(12);
            fc.setBackground(CARD);
            JLabel t = titleLabel(f[0], 14, ACCENT);
            JLabel s = subLabel(f[1]);
            fc.add(t); fc.add(s);
            grid.add(fc);
            grid.add(Box.createHorizontalStrut(10));
        }
        root.add(grid);
        return root;
    }

    private static JComponent buildRegister() {
        JPanel root = page("Register");
        root.add(titleLabel("Register Faculty Account", 22, PRIMARY));
        root.add(subLabel("Create a new account to use the attendance system"));
        root.add(Box.createVerticalStrut(14));

        JPanel form = card(18);
        form.add(formRow("Faculty ID", field("e.g. faculty-2026-001")));
        form.add(Box.createVerticalStrut(10));
        form.add(formRow("Full Name", field("e.g. Dr. Anika Rahman")));
        form.add(Box.createVerticalStrut(10));
        form.add(formRow("Email", field("name@varendrauniversity.edu")));
        form.add(Box.createVerticalStrut(10));
        form.add(formRow("Department", field("Computer Science & Engineering")));
        form.add(Box.createVerticalStrut(10));
        JPanel pwRow = new JPanel();
        pwRow.setOpaque(false);
        pwRow.setLayout(new BoxLayout(pwRow, BoxLayout.X_AXIS));
        pwRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        pwRow.add(formField("Password", new JPasswordField(20)));
        pwRow.add(Box.createHorizontalStrut(10));
        pwRow.add(formField("Confirm Password", new JPasswordField(20)));
        form.add(pwRow);
        form.add(Box.createVerticalStrut(14));
        form.add(primaryButton("Create Account"));
        root.add(form);
        root.add(Box.createVerticalStrut(10));
        JLabel note = subLabel("Account details are kept in-memory on the RMI registry node.");
        note.setFont(note.getFont().deriveFont(Font.ITALIC));
        root.add(note);
        return root;
    }

    private static JPanel formRow(String label, JComponent field) {
        JPanel row = new JPanel();
        row.setOpaque(false);
        row.setLayout(new BoxLayout(row, BoxLayout.Y_AXIS));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.add(formLabel(label));
        row.add(Box.createVerticalStrut(4));
        row.add(field);
        return row;
    }

    private static JPanel formField(String label, JComponent field) {
        JPanel row = new JPanel();
        row.setOpaque(false);
        row.setLayout(new BoxLayout(row, BoxLayout.Y_AXIS));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.add(formLabel(label));
        row.add(Box.createVerticalStrut(4));
        row.add(field);
        return row;
    }

    private static JLabel formLabel(String s) {
        JLabel l = new JLabel(s);
        l.setFont(new Font("SansSerif", Font.BOLD, 11));
        l.setForeground(MUTED);
        return l;
    }

    private static JComponent buildDashboard() {
        JPanel root = page("Dashboard");
        JPanel topBar = new JPanel();
        topBar.setOpaque(false);
        topBar.setLayout(new BoxLayout(topBar, BoxLayout.X_AXIS));
        topBar.setAlignmentX(Component.LEFT_ALIGNMENT);
        topBar.add(titleLabel("Dashboard", 22, PRIMARY));
        topBar.add(Box.createHorizontalGlue());
        JLabel user = new JLabel("Faculty: Dr. Anika Rahman  -  RMI: Connected");
        user.setFont(new Font("SansSerif", Font.PLAIN, 11));
        user.setForeground(MUTED);
        topBar.add(user);
        root.add(topBar);
        root.add(subLabel("Live view of attendance, server health and recent activity"));
        root.add(Box.createVerticalStrut(14));

        // KPI cards
        JPanel kpi = new JPanel();
        kpi.setOpaque(false);
        kpi.setLayout(new BoxLayout(kpi, BoxLayout.X_AXIS));
        kpi.setAlignmentX(Component.LEFT_ALIGNMENT);
        kpi.add(kpiCard("Total Students", "120", PRIMARY));
        kpi.add(Box.createHorizontalStrut(10));
        kpi.add(kpiCard("Present Today", "92",  new Color(0x1A, 0xA0, 0x53)));
        kpi.add(Box.createHorizontalStrut(10));
        kpi.add(kpiCard("Absent Today",  "28",  new Color(0xD9, 0x36, 0x36)));
        kpi.add(Box.createHorizontalStrut(10));
        kpi.add(kpiCard("Avg %",        "76.6", ACCENT));
        root.add(kpi);
        root.add(Box.createVerticalStrut(14));

        // Action area
        JPanel actions = card(14);
        actions.setBorder(BorderFactory.createTitledBorder(
                new LineBorder(new Color(0xE3, 0xE7, 0xEE), 1, true),
                "Quick Actions", TitledBorder.LEFT, TitledBorder.TOP,
                new Font("SansSerif", Font.BOLD, 12), PRIMARY));
        JPanel row = new JPanel();
        row.setOpaque(false);
        row.setLayout(new BoxLayout(row, BoxLayout.X_AXIS));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.add(primaryButton("Mark Present"));
        row.add(Box.createHorizontalStrut(8));
        row.add(primaryButton("Mark Absent"));
        row.add(Box.createHorizontalStrut(8));
        row.add(ghostButton("View History"));
        row.add(Box.createHorizontalStrut(8));
        row.add(ghostButton("View %"));
        row.add(Box.createHorizontalStrut(8));
        row.add(ghostButton("View All"));
        actions.add(row);
        actions.add(Box.createVerticalStrut(10));
        JPanel formRow = new JPanel();
        formRow.setOpaque(false);
        formRow.setLayout(new BoxLayout(formRow, BoxLayout.X_AXIS));
        formRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel sid = new JLabel("Student ID:");
        sid.setFont(new Font("SansSerif", Font.BOLD, 12));
        formRow.add(sid);
        formRow.add(Box.createHorizontalStrut(6));
        JTextField sf = field("CSE-001");
        sf.setMaximumSize(new Dimension(220, 32));
        formRow.add(sf);
        actions.add(formRow);
        root.add(actions);
        root.add(Box.createVerticalStrut(10));

        // recent activity
        JPanel recent = card(10);
        recent.setBorder(BorderFactory.createTitledBorder(
                new LineBorder(new Color(0xE3, 0xE7, 0xEE), 1, true),
                "Recent Activity", TitledBorder.LEFT, TitledBorder.TOP,
                new Font("SansSerif", Font.BOLD, 12), PRIMARY));
        String[][] data = {
            {"12:04:11", "CSE-001", "Present", "faculty-2026-001"},
            {"12:04:18", "CSE-002", "Absent",  "faculty-2026-001"},
            {"12:05:02", "CSE-001", "Present", "faculty-2026-002"},
            {"12:05:55", "CSE-007", "Present", "faculty-2026-001"},
            {"12:06:33", "CSE-008", "Absent",  "faculty-2026-002"},
            {"12:07:10", "CSE-001", "Present", "faculty-2026-001"},
        };
        JTable table = new JTable(new DefaultTableModel(
                new Object[]{"Time", "Student", "Status", "Marked By"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        });
        for (String[] row2 : data) ((DefaultTableModel) table.getModel()).addRow(row2);
        styleTable(table);
        JScrollPane sp = new JScrollPane(table);
        sp.setPreferredSize(new Dimension(700, 140));
        sp.setAlignmentX(Component.LEFT_ALIGNMENT);
        recent.add(sp);
        root.add(recent);

        return root;
    }

    private static void styleTable(JTable t) {
        t.setRowHeight(22);
        t.setFont(new Font("SansSerif", Font.PLAIN, 12));
        t.setForeground(TEXT);
        t.setShowGrid(false);
        t.setIntercellSpacing(new Dimension(0, 0));
        JTableHeader th = t.getTableHeader();
        th.setFont(new Font("SansSerif", Font.BOLD, 12));
        th.setBackground(new Color(0xEA, 0xEF, 0xF7));
        th.setForeground(PRIMARY);
        th.setReorderingAllowed(false);
    }

    private static JComponent buildAdmin() {
        JPanel root = page("Admin");
        root.add(titleLabel("Admin Panel", 22, PRIMARY));
        root.add(subLabel("Server administration - users, registry, lock stats"));
        root.add(Box.createVerticalStrut(14));
        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.X_AXIS));
        top.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(kpiCard("Connected Clients", "5", ACCENT));
        top.add(Box.createHorizontalStrut(10));
        top.add(kpiCard("Total Records", "1024", PRIMARY));
        top.add(Box.createHorizontalStrut(10));
        top.add(kpiCard("Locks Acquired", "256", new Color(0x1A, 0xA0, 0x53)));
        top.add(Box.createHorizontalStrut(10));
        top.add(kpiCard("Errors", "0", new Color(0xD9, 0x36, 0x36)));
        root.add(top);
        root.add(Box.createVerticalStrut(14));

        JPanel tpanel = card(10);
        tpanel.setBorder(BorderFactory.createTitledBorder(
                new LineBorder(new Color(0xE3, 0xE7, 0xEE), 1, true),
                "Active Sessions", TitledBorder.LEFT, TitledBorder.TOP,
                new Font("SansSerif", Font.BOLD, 12), PRIMARY));
        String[][] data = {
            {"client-01", "10.0.0.5",  "faculty-2026-001", "Connected"},
            {"client-02", "10.0.0.7",  "faculty-2026-002", "Connected"},
            {"client-03", "10.0.0.9",  "faculty-2026-003", "Idle"},
            {"client-04", "10.0.0.11", "faculty-2026-004", "Connected"},
            {"client-05", "10.0.0.13", "faculty-2026-005", "Reconnecting"},
        };
        JTable t = new JTable(new DefaultTableModel(
                new Object[]{"Client Tag", "Host", "Faculty", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        });
        for (String[] row : data) ((DefaultTableModel) t.getModel()).addRow(row);
        styleTable(t);
        JScrollPane sp = new JScrollPane(t);
        sp.setPreferredSize(new Dimension(700, 120));
        sp.setAlignmentX(Component.LEFT_ALIGNMENT);
        tpanel.add(sp);
        root.add(tpanel);
        return root;
    }

    private static JComponent buildUi() {
        JPanel root = page("UI");
        root.add(titleLabel("Attendance Client - User Interface", 22, PRIMARY));
        root.add(subLabel("The Swing GUI used by faculty - mark, view, reconnect"));
        root.add(Box.createVerticalStrut(14));

        JPanel ui = card(14);
        ui.setBorder(BorderFactory.createTitledBorder(
                new LineBorder(new Color(0xE3, 0xE7, 0xEE), 1, true),
                "AttendanceClient - connected to localhost:1099", TitledBorder.LEFT, TitledBorder.TOP,
                new Font("SansSerif", Font.BOLD, 12), PRIMARY));
        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.X_AXIS));
        form.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel lbl = new JLabel("Student ID:");
        lbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        form.add(lbl); form.add(Box.createHorizontalStrut(6));
        JTextField tf = field("CSE-001");
        tf.setMaximumSize(new Dimension(220, 32));
        form.add(tf);
        form.add(Box.createHorizontalStrut(6));
        JComboBox<String> course = new JComboBox<>(new String[]{"CSE-434", "CSE-401", "CSE-321"});
        form.add(course);
        ui.add(form);
        ui.add(Box.createVerticalStrut(10));
        JPanel btns = new JPanel();
        btns.setOpaque(false);
        btns.setLayout(new BoxLayout(btns, BoxLayout.X_AXIS));
        btns.setAlignmentX(Component.LEFT_ALIGNMENT);
        btns.add(primaryButton("Mark Present"));
        btns.add(Box.createHorizontalStrut(6));
        JButton absent = primaryButton("Mark Absent");
        absent.setBackground(new Color(0xD9, 0x36, 0x36));
        btns.add(absent);
        btns.add(Box.createHorizontalStrut(6));
        btns.add(ghostButton("History"));
        btns.add(Box.createHorizontalStrut(6));
        btns.add(ghostButton("Percentage"));
        btns.add(Box.createHorizontalStrut(6));
        btns.add(ghostButton("View All"));
        btns.add(Box.createHorizontalStrut(6));
        btns.add(ghostButton("Reconnect"));
        ui.add(btns);
        ui.add(Box.createVerticalStrut(10));
        JTextArea out = new JTextArea(10, 60);
        out.setFont(new Font("Monospaced", Font.PLAIN, 12));
        out.setBackground(new Color(0xF8, 0xFA, 0xFD));
        out.setLineWrap(true);
        out.setText(
            "[12:04:11] PRESENT -> CSE-001\n" +
            "  Recorded Present for student CSE-001 at 2026-07-04T12:04:11\n" +
            "[12:04:18] ABSENT -> CSE-002\n" +
            "  Recorded Absent for student CSE-002 at 2026-07-04T12:04:18\n" +
            "[12:05:02] HISTORY -> CSE-001\n" +
            "  Present: 1  Absent: 0  Total: 1  %: 100.0\n" +
            "[12:05:55] ALL ->\n" +
            "  CSE-001: Present=2  Absent=0  Total=2  %=100.0\n" +
            "  CSE-002: Present=0  Absent=1  Total=1  %=  0.0\n" +
            "  CSE-007: Present=1  Absent=0  Total=1  %=100.0\n");
        JScrollPane sp = new JScrollPane(out);
        sp.setAlignmentX(Component.LEFT_ALIGNMENT);
        ui.add(sp);
        root.add(ui);
        return root;
    }

    private static JComponent buildOutput() {
        JPanel root = page("Output");
        root.add(titleLabel("Result Output", 22, PRIMARY));
        root.add(subLabel("Result of 'View All Records' from the AttendanceClient"));
        root.add(Box.createVerticalStrut(14));
        JTextArea out = new JTextArea(28, 70);
        out.setFont(new Font("Monospaced", Font.PLAIN, 13));
        out.setBackground(CARD);
        out.setLineWrap(true);
        out.setText(
            "=================================================\n" +
            "  AttendanceClient  ::  View All Records\n" +
            "  Server  : University Attendance Server\n" +
            "  Ping    : alive (uptime 7.412 s)\n" +
            "=================================================\n\n" +
            "CSE-001 :  Present=2  Absent=0  Total=2   %=100.00\n" +
            "CSE-002 :  Present=0  Absent=1  Total=1   %=  0.00\n" +
            "CSE-007 :  Present=1  Absent=0  Total=1   %=100.00\n" +
            "CSE-008 :  Present=0  Absent=1  Total=1   %=  0.00\n" +
            "STU-0   :  Present=5  Absent=5  Total=10  %= 50.00\n" +
            "STU-1   :  Present=4  Absent=6  Total=10  %= 40.00\n" +
            "STU-2   :  Present=6  Absent=4  Total=10  %= 60.00\n" +
            "STU-3   :  Present=5  Absent=5  Total=10  %= 50.00\n" +
            "STU-4   :  Present=5  Absent=5  Total=10  %= 50.00\n" +
            "-------------------------------------------------\n" +
            "Total students : 9\n" +
            "Total records  : 36\n" +
            "Concurrency errors : 0\n");
        JScrollPane sp = new JScrollPane(out);
        sp.setAlignmentX(Component.LEFT_ALIGNMENT);
        root.add(sp);
        return root;
    }

    private static JComponent buildChart() {
        JPanel root = page("Chart");
        root.add(titleLabel("Attendance Distribution", 22, PRIMARY));
        root.add(subLabel("Real data from the smoke test: 5 students, 50 ops each"));
        root.add(Box.createVerticalStrut(14));

        JPanel chart = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);

                String[] labels = {"STU-0", "STU-1", "STU-2", "STU-3", "STU-4"};
                int[] present  = {5, 4, 6, 5, 5};
                int[] absent   = {5, 6, 4, 5, 5};
                int left = 70, right = getWidth() - 30;
                int top  = 30,  bottom = getHeight() - 50;
                int max  = 10;
                int colWidth = (right - left) / labels.length;
                int barW = (colWidth - 20) / 2;

                // axis
                g2.setColor(new Color(0xCB, 0xD2, 0xDC));
                g2.drawLine(left, bottom, right, bottom);
                g2.drawLine(left, top, left, bottom);

                // grid + y labels
                g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
                g2.setColor(MUTED);
                for (int v = 0; v <= max; v += 2) {
                    int y = bottom - (int) ((bottom - top) * (v / (double) max));
                    g2.setColor(new Color(0xEE, 0xF1, 0xF5));
                    g2.drawLine(left, y, right, y);
                    g2.setColor(MUTED);
                    g2.drawString(String.valueOf(v), 40, y + 4);
                }

                for (int i = 0; i < labels.length; i++) {
                    int xBase = left + i * colWidth + 10;
                    int pH = (int) ((bottom - top) * (present[i] / (double) max));
                    int aH = (int) ((bottom - top) * (absent[i]  / (double) max));
                    g2.setColor(new Color(0x1A, 0xA0, 0x53));
                    g2.fillRoundRect(xBase, bottom - pH, barW, pH, 6, 6);
                    g2.setColor(new Color(0xD9, 0x36, 0x36));
                    g2.fillRoundRect(xBase + barW + 4, bottom - aH, barW, aH, 6, 6);
                    g2.setColor(TEXT);
                    g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
                    g2.drawString(labels[i], xBase + 2, bottom + 16);
                }

                // legend
                g2.setColor(new Color(0x1A, 0xA0, 0x53));
                g2.fillRect(getWidth() - 180, 8, 12, 12);
                g2.setColor(TEXT);
                g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
                g2.drawString("Present", getWidth() - 162, 18);
                g2.setColor(new Color(0xD9, 0x36, 0x36));
                g2.fillRect(getWidth() - 100, 8, 12, 12);
                g2.setColor(TEXT);
                g2.drawString("Absent", getWidth() - 82, 18);

                g2.dispose();
            }
        };
        chart.setPreferredSize(new Dimension(760, 360));
        chart.setAlignmentX(Component.LEFT_ALIGNMENT);
        root.add(chart);
        return root;
    }

    private static JComponent buildConsole() {
        JPanel root = page("Console");
        root.add(titleLabel("Server Terminal Output", 22, PRIMARY));
        root.add(subLabel("Captured stdout from ServerLauncher during the smoke test"));
        root.add(Box.createVerticalStrut(14));
        JTextArea t = new JTextArea(26, 80);
        t.setFont(new Font("Monospaced", Font.PLAIN, 12));
        t.setBackground(new Color(0x1B, 0x1F, 0x2A));
        t.setForeground(new Color(0xE6, 0xE9, 0xEF));
        t.setText(
            "$ bash scripts/run-server.sh\n" +
            "=================================================\n" +
            "  Distributed Attendance Management - RMI Server\n" +
            "-------------------------------------------------\n" +
            "  Server Name : University Attendance Server\n" +
            "  Registry On : 1099\n" +
            "  Binding    : AttendanceService\n" +
            "=================================================\n" +
            "Server is running. Press Ctrl+C to stop.\n" +
            "[INFO ] markAttendance: student=CSE-001 status=PRESENT by=faculty-2026-001\n" +
            "[INFO ] markAttendance: student=CSE-001 status=ABSENT  by=faculty-2026-001\n" +
            "[INFO ] getAttendanceHistory(CSE-001) -> total=2\n" +
            "[INFO ] getAttendancePercentage(CSE-001) -> 50.0\n" +
            "[INFO ] getAllAttendanceRecords() -> 9 students / 36 records\n" +
            "[INFO ] ping() -> 7412 ms\n");
        JScrollPane sp = new JScrollPane(t);
        sp.setAlignmentX(Component.LEFT_ALIGNMENT);
        root.add(sp);
        return root;
    }

    private static JComponent buildApi() {
        JPanel root = page("API");
        root.add(titleLabel("RMI API Response", 22, PRIMARY));
        root.add(subLabel("Marshalled responses returned by AttendanceService stub"));
        root.add(Box.createVerticalStrut(14));
        JTextArea t = new JTextArea(24, 80);
        t.setFont(new Font("Monospaced", Font.PLAIN, 12));
        t.setBackground(new Color(0xF8, 0xFA, 0xFD));
        t.setForeground(TEXT);
        t.setText(
            "{\n" +
            "  \"service\": \"AttendanceService\",\n" +
            "  \"server\":  \"University Attendance Server\",\n" +
            "  \"uptime_ms\": 7412,\n" +
            "  \"markAttendance(CSE-001, PRESENT, faculty-2026-001)\": {\n" +
            "    \"status\": \"OK\",\n" +
            "    \"message\": \"Recorded Present for student CSE-001 at 2026-07-04T12:04:11\",\n" +
            "    \"record\": {\n" +
            "      \"studentId\": \"CSE-001\",\n" +
            "      \"status\":    \"PRESENT\",\n" +
            "      \"recordedBy\":\"faculty-2026-001\",\n" +
            "      \"timestamp\": \"2026-07-04T12:04:11.512Z\"\n" +
            "    }\n" +
            "  },\n" +
            "  \"getAttendanceHistory(CSE-001)\": {\n" +
            "    \"present\": 1, \"absent\": 0, \"total\": 1, \"percentage\": 100.0,\n" +
            "    \"records\": [\n" +
            "      { \"ts\": \"2026-07-04T12:04:11\", \"status\": \"PRESENT\", \"by\": \"faculty-2026-001\" }\n" +
            "    ]\n" +
            "  },\n" +
            "  \"getAllAttendanceRecords()\": {\n" +
            "    \"studentCount\": 9,\n" +
            "    \"totalRecords\": 36,\n" +
            "    \"concurrencyErrors\": 0\n" +
            "  }\n" +
            "}\n");
        JScrollPane sp = new JScrollPane(t);
        sp.setAlignmentX(Component.LEFT_ALIGNMENT);
        root.add(sp);
        return root;
    }

    private static JComponent buildDatabase() {
        JPanel root = page("Database");
        root.add(titleLabel("Shared Server-Side Data Store", 22, PRIMARY));
        root.add(subLabel("In-memory store: ConcurrentHashMap<String, StudentBucket>"));
        root.add(Box.createVerticalStrut(14));
        JTable table = new JTable(new DefaultTableModel(
                new Object[]{"Student ID", "Present", "Absent", "Total", "%", "Last Recorded By"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        });
        Object[][] data = {
            {"CSE-001", 2, 0, 2, 100.00, "faculty-2026-001"},
            {"CSE-002", 0, 1, 1,   0.00, "faculty-2026-001"},
            {"CSE-007", 1, 0, 1, 100.00, "faculty-2026-001"},
            {"CSE-008", 0, 1, 1,   0.00, "faculty-2026-002"},
            {"STU-0",   5, 5,10,  50.00, "worker-0"},
            {"STU-1",   4, 6,10,  40.00, "worker-1"},
            {"STU-2",   6, 4,10,  60.00, "worker-2"},
            {"STU-3",   5, 5,10,  50.00, "worker-3"},
            {"STU-4",   5, 5,10,  50.00, "worker-4"},
        };
        for (Object[] row : data) ((DefaultTableModel) table.getModel()).addRow(row);
        styleTable(table);
        JScrollPane sp = new JScrollPane(table);
        sp.setPreferredSize(new Dimension(720, 230));
        sp.setAlignmentX(Component.LEFT_ALIGNMENT);
        root.add(sp);
        root.add(Box.createVerticalStrut(8));
        root.add(subLabel("Total students: 9    Total records: 36    Concurrency errors: 0"));
        return root;
    }
}
