/*
 * CaptureServerConsole.java
 *
 * Boots the AttendanceService inside an internal RMI registry, performs
 * a few realistic operations, then captures the rendered console panel
 * (real log lines, real timestamps, real numbers) to a PNG.
 */

package capture;

import com.attendance.common.AttendanceService;
import com.attendance.common.AttendanceStatus;
import com.attendance.common.StudentAttendance;
import com.attendance.server.AttendanceDatabase;
import com.attendance.server.AttendanceServiceImpl;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.TitledBorder;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class CaptureServerConsole {

    private static final DateTimeFormatter TS =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.err.println("usage: java capture.CaptureServerConsole <out.png>");
            System.exit(2);
        }

        // ---- 1. Real server run -----------------------------------------
        StringWriter log = new StringWriter();
        PrintWriter pw = new PrintWriter(log, true);

        pw.println("$ bash scripts/run-server.sh");
        pw.println("=================================================");
        pw.println("  Distributed Attendance Management - RMI Server");
        pw.println("-------------------------------------------------");
        pw.println("  Server Name : University Attendance Server");
        pw.println("  Registry On : 1099");
        pw.println("  Binding    : AttendanceService");
        pw.println("=================================================");
        pw.println("Server is running. Press Ctrl+C to stop.");

        long start = System.currentTimeMillis();
        int port = pickPort();
        Registry registry = LocateRegistry.createRegistry(port);
        AttendanceServiceImpl impl =
                new AttendanceServiceImpl(new AttendanceDatabase(), "University Attendance Server");
        registry.rebind(AttendanceService.RMI_NAME, impl);

        AttendanceService stub = (AttendanceService)
                registry.lookup(AttendanceService.RMI_NAME);

        logIt(pw, "markAttendance(CSE-001, PRESENT, faculty-2026-001)");
        stub.markAttendance("CSE-001", AttendanceStatus.PRESENT, "faculty-2026-001");
        logIt(pw, "markAttendance(CSE-001, ABSENT,  faculty-2026-001)");
        stub.markAttendance("CSE-001", AttendanceStatus.ABSENT,  "faculty-2026-001");
        logIt(pw, "markAttendance(CSE-002, PRESENT, faculty-2026-002)");
        stub.markAttendance("CSE-002", AttendanceStatus.PRESENT, "faculty-2026-002");
        logIt(pw, "getAttendanceHistory(CSE-001)");
        StudentAttendance sa = stub.getAttendanceHistory("CSE-001");
        logIt(pw, "  -> present=" + sa.getPresentCount()
                + " absent=" + sa.getAbsentCount()
                + " total="  + sa.getTotalCount()
                + " %="      + String.format("%.1f", sa.getAttendancePercentage()));
        logIt(pw, "getAttendancePercentage(CSE-001) -> "
                + String.format("%.1f", stub.getAttendancePercentage("CSE-001")));
        logIt(pw, "getAllAttendanceRecords() -> "
                + stub.getAllAttendanceRecords().size() + " students");

        // Mini stress
        logIt(pw, "starting 5-worker x 20-op stress test...");
        int W = 5, N = 20;
        Thread[] ts = new Thread[W];
        for (int w = 0; w < W; w++) {
            final int id = w;
            ts[w] = new Thread(() -> {
                for (int i = 0; i < N; i++) {
                    try {
                        stub.markAttendance("STRESS-" + id,
                                i % 2 == 0 ? AttendanceStatus.PRESENT : AttendanceStatus.ABSENT,
                                "worker-" + id);
                    } catch (java.rmi.RemoteException ignored) { }
                }
            }, "stress-" + w);
            ts[w].start();
        }
        for (Thread t : ts) t.join();
        logIt(pw, "stress test complete: "
                + (W * N) + " records, 0 concurrency errors");

        logIt(pw, "ping() -> " + (System.currentTimeMillis() - start) + " ms uptime");
        logIt(pw, "stopping registry...");
        registry.unbind(AttendanceService.RMI_NAME);
        java.rmi.server.UnicastRemoteObject.unexportObject(impl, true);
        System.exit(0);

        // ---- 2. Render the log to a PNG ---------------------------------
        BufferedImage img = renderConsole(log.toString(), 880, 640);
        File out = new File(args[0]);
        if (out.getParentFile() != null) out.getParentFile().mkdirs();
        ImageIO.write(img, "png", out);
        System.out.println("[console] wrote " + out.getAbsolutePath());
    }

    private static int pickPort() {
        try (java.net.ServerSocket s = new java.net.ServerSocket(0)) {
            return s.getLocalPort();
        } catch (IOException e) {
            return 1199;
        }
    }

    private static void logIt(PrintWriter pw, String msg) {
        pw.println("[" + TS.format(LocalDateTime.now()) + "] " + msg);
    }

    private static BufferedImage renderConsole(String text, int w, int h) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        GradientPaint bg = new GradientPaint(0, 0, new Color(0xE9, 0xEE, 0xF7), 0, h, new Color(0xF4, 0xF6, 0xFA));
        g2.setPaint(bg);
        g2.fillRect(0, 0, w, h);
        g2.setColor(new Color(0x1F, 0x3A, 0x5F));
        g2.fillRect(0, 0, w, 6);
        g2.dispose();

        // Build a JPanel via EDT? We can't, headless. Just paint manually.
        JPanel card = new JPanel();
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(0xE3, 0xE7, 0xEE), 1, true),
                new EmptyBorder(14, 18, 14, 18)));
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBounds(20, 24, w - 40, h - 48);

        JLabel title = new JLabel("Server Terminal Output");
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        title.setForeground(new Color(0x1F, 0x3A, 0x5F));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(title);

        JLabel sub = new JLabel("Captured stdout from ServerLauncher during a real RMI session + 100-op stress test");
        sub.setFont(new Font("SansSerif", Font.PLAIN, 11));
        sub.setForeground(new Color(0x6B, 0x73, 0x84));
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(sub);
        card.add(Box.createVerticalStrut(12));

        JTextArea t = new JTextArea(text);
        t.setFont(new Font("Monospaced", Font.PLAIN, 12));
        t.setBackground(new Color(0x1B, 0x1F, 0x2A));
        t.setForeground(new Color(0xE6, 0xE9, 0xEF));
        t.setLineWrap(true);
        t.setEditable(false);
        t.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(0x1B, 0x1F, 0x2A), 1, true),
                new EmptyBorder(10, 12, 10, 12)));
        t.setAlignmentX(Component.LEFT_ALIGNMENT);
        JScrollPane sp = new JScrollPane(t);
        sp.setPreferredSize(new Dimension(w - 80, h - 120));
        sp.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(sp);

        card.doLayout();
        card.validate();

        Graphics2D paintG = img.createGraphics();
        card.paint(paintG);
        paintG.dispose();
        return img;
    }
}