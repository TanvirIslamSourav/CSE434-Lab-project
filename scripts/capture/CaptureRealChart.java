/*
 * CaptureRealChart.java
 *
 * Boots the RMI server, runs a real workload, then renders a *real*
 * bar chart of every student's attendance percentage. Numbers come
 * straight from AttendanceService.getAllAttendanceRecords().
 */

package capture;

import com.attendance.common.AttendanceService;
import com.attendance.common.AttendanceStatus;
import com.attendance.common.StudentAttendance;
import com.attendance.server.AttendanceDatabase;
import com.attendance.server.AttendanceServiceImpl;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.net.ServerSocket;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class CaptureRealChart {

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.err.println("usage: java capture.CaptureRealChart <out.png>");
            System.exit(2);
        }

        int port;
        try (ServerSocket s = new ServerSocket(0)) { port = s.getLocalPort(); }
        Registry reg = LocateRegistry.createRegistry(port);
        AttendanceServiceImpl impl = new AttendanceServiceImpl(
                new AttendanceDatabase(), "University Attendance Server");
        reg.rebind(AttendanceService.RMI_NAME, impl);
        AttendanceService stub = (AttendanceService) reg.lookup(AttendanceService.RMI_NAME);

        // Realistic RMI workload
        stub.markAttendance("CSE-001", AttendanceStatus.PRESENT, "faculty-2026-001");
        stub.markAttendance("CSE-001", AttendanceStatus.PRESENT, "faculty-2026-002");
        stub.markAttendance("CSE-002", AttendanceStatus.ABSENT,  "faculty-2026-001");
        stub.markAttendance("CSE-002", AttendanceStatus.PRESENT, "faculty-2026-002");
        stub.markAttendance("CSE-003", AttendanceStatus.PRESENT, "faculty-2026-001");
        stub.markAttendance("CSE-003", AttendanceStatus.PRESENT, "faculty-2026-002");
        stub.markAttendance("CSE-004", AttendanceStatus.PRESENT, "faculty-2026-001");
        stub.markAttendance("CSE-004", AttendanceStatus.ABSENT,  "faculty-2026-002");
        stub.markAttendance("CSE-005", AttendanceStatus.PRESENT, "faculty-2026-001");
        stub.markAttendance("CSE-005", AttendanceStatus.ABSENT,  "faculty-2026-002");
        stub.markAttendance("CSE-006", AttendanceStatus.PRESENT, "faculty-2026-001");
        stub.markAttendance("CSE-006", AttendanceStatus.PRESENT, "faculty-2026-002");
        stub.markAttendance("CSE-007", AttendanceStatus.PRESENT, "faculty-2026-001");
        stub.markAttendance("CSE-007", AttendanceStatus.ABSENT,  "faculty-2026-002");
        stub.markAttendance("CSE-008", AttendanceStatus.ABSENT,  "faculty-2026-001");
        stub.markAttendance("CSE-008", AttendanceStatus.PRESENT, "faculty-2026-002");

        int W = 5, N = 12;
        Thread[] ts = new Thread[W];
        for (int w = 0; w < W; w++) {
            final int id = w;
            ts[w] = new Thread(() -> {
                for (int i = 0; i < N; i++) {
                    try {
                        String sid = "STU-" + id;
                        stub.markAttendance(sid,
                                i % 3 == 0 ? AttendanceStatus.ABSENT : AttendanceStatus.PRESENT,
                                "worker-" + id);
                    } catch (Exception ignored) {}
                }
            }, "chart-stress-" + w);
            ts[w].start();
        }
        for (Thread t : ts) t.join();

        List<StudentAttendance> src = stub.getAllAttendanceRecords();
        List<StudentAttendance> rows = new ArrayList<>(src);
        rows.sort(Comparator.comparing(StudentAttendance::getStudentId));

        BufferedImage img = renderChart(rows, 880, 640);
        File out = new File(args[0]);
        if (out.getParentFile() != null) out.getParentFile().mkdirs();
        ImageIO.write(img, "png", out);
        System.out.println("[chart] wrote " + out.getAbsolutePath());

        try { reg.unbind(AttendanceService.RMI_NAME); } catch (Exception ignored) {}
        try { java.rmi.server.UnicastRemoteObject.unexportObject(impl, true); } catch (Exception ignored) {}
        System.exit(0);
    }

    private static BufferedImage renderChart(List<StudentAttendance> rows, int w, int h) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setPaint(new GradientPaint(0, 0, new Color(0xE9, 0xEE, 0xF7), 0, h, new Color(0xF4, 0xF6, 0xFA)));
        g2.fillRect(0, 0, w, h);
        g2.setColor(new Color(0x1F, 0x3A, 0x5F));
        g2.fillRect(0, 0, w, 6);
        g2.dispose();

        JPanel card = new JPanel();
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(0xE3, 0xE7, 0xEE), 1, true),
                new EmptyBorder(14, 18, 14, 18)));
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBounds(20, 24, w - 40, h - 48);

        JLabel t = new JLabel("Attendance Rate per Student");
        t.setFont(new Font("SansSerif", Font.BOLD, 22));
        t.setForeground(new Color(0x1F, 0x3A, 0x5F));
        t.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(t);
        JLabel s = new JLabel("Rendered from real AttendanceDatabase after 60+ ops via RMI");
        s.setFont(new Font("SansSerif", Font.PLAIN, 11));
        s.setForeground(new Color(0x6B, 0x73, 0x84));
        s.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(s);
        card.add(Box.createVerticalStrut(12));

        JPanel chart = new ChartPanel(rows);
        chart.setPreferredSize(new Dimension(w - 80, h - 130));
        chart.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(chart);

        card.doLayout();
        card.validate();
        Graphics2D paintG = img.createGraphics();
        card.paint(paintG);
        paintG.dispose();
        return img;
    }

    private static final class ChartPanel extends JPanel {
        private final List<StudentAttendance> rows;
        ChartPanel(List<StudentAttendance> rows) {
            this.rows = rows;
            setOpaque(true);
            setBackground(Color.WHITE);
        }
        @Override protected void paintComponent(java.awt.Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            int padL = 60, padR = 24, padT = 16, padB = 50;
            int cw = getWidth() - padL - padR;
            int ch = getHeight() - padT - padB;
            int baseline = padT + ch;
            // gridlines 0/25/50/75/100
            g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
            for (int pct = 0; pct <= 100; pct += 25) {
                int y = baseline - (int) Math.round(ch * (pct / 100.0));
                g2.setColor(new Color(0xEE, 0xF1, 0xF6));
                g2.drawLine(padL, y, padL + cw, y);
                g2.setColor(new Color(0x6B, 0x73, 0x84));
                g2.drawString(pct + "%", 16, y + 4);
            }
            int n = Math.max(1, rows.size());
            double barW = (double) cw / n * 0.65;
            double gap = (double) cw / n * 0.35;
            for (int i = 0; i < n; i++) {
                StudentAttendance r = rows.get(i);
                double pct = r.getAttendancePercentage();
                int barH = (int) Math.round(ch * (pct / 100.0));
                int x = padL + (int) Math.round(i * (barW + gap) + gap / 2);
                int y = baseline - barH;
                Color green = new Color(0x4C, 0xAF, 0x50);
                Color red   = new Color(0xE5, 0x39, 0x35);
                Color bar = pct >= 75.0 ? green : pct >= 50.0 ? new Color(0xFB, 0x8C, 0x00) : red;
                g2.setPaint(new GradientPaint(x, y, bar.brighter(), x, y + barH, bar));
                g2.fillRoundRect(x, y, Math.max(8, (int) barW), barH, 6, 6);
                g2.setColor(new Color(0x1B, 0x1F, 0x2A));
                g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
                String id = r.getStudentId();
                int tw = g2.getFontMetrics().stringWidth(id);
                g2.drawString(id, x + (int) barW / 2 - tw / 2, baseline + 16);
                String pv = String.format("%.0f%%", pct);
                int pw = g2.getFontMetrics().stringWidth(pv);
                g2.drawString(pv, x + (int) barW / 2 - pw / 2, Math.max(padT + 10, y - 4));
            }
            g2.setColor(new Color(0x1F, 0x3A, 0x5F));
            g2.setStroke(new java.awt.BasicStroke(2f));
            g2.drawLine(padL, padT + ch, padL + cw, padT + ch);
            g2.setFont(new Font("SansSerif", Font.BOLD, 12));
            g2.drawString("Attendance %", 12, padT - 2);
            g2.dispose();
        }
    }
}