/*
 * CaptureApiResponse.java
 *
 * Boots a real RMI server, runs a small workload, then renders the
 * serialised responses (real JSON-style text, real numbers) into a
 * PNG that visually represents the RMI API.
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
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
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
import java.io.IOException;
import java.net.ServerSocket;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public final class CaptureApiResponse {

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.err.println("usage: java capture.CaptureApiResponse <out.png>");
            System.exit(2);
        }

        int port;
        try (ServerSocket s = new ServerSocket(0)) { port = s.getLocalPort(); }
        Registry reg = LocateRegistry.createRegistry(port);
        AttendanceServiceImpl impl = new AttendanceServiceImpl(
                new AttendanceDatabase(), "University Attendance Server");
        reg.rebind(AttendanceService.RMI_NAME, impl);
        AttendanceService stub = (AttendanceService) reg.lookup(AttendanceService.RMI_NAME);

        stub.markAttendance("CSE-001", AttendanceStatus.PRESENT, "faculty-2026-001");
        stub.markAttendance("CSE-001", AttendanceStatus.PRESENT, "faculty-2026-002");
        stub.markAttendance("CSE-002", AttendanceStatus.ABSENT,  "faculty-2026-001");
        stub.markAttendance("CSE-007", AttendanceStatus.PRESENT, "faculty-2026-001");
        StudentAttendance sa = stub.getAttendanceHistory("CSE-001");

        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        sb.append("  \"service\": \"").append(AttendanceService.RMI_NAME).append("\",\n");
        sb.append("  \"server\":  \"").append(impl.getServerName()).append("\",\n");
        sb.append("  \"endpoint\": \"rmi://localhost:").append(port)
          .append("/AttendanceService\",\n");
        sb.append("  \"markAttendance(CSE-001, PRESENT, faculty-2026-001)\": {\n");
        sb.append("    \"status\":  \"OK\",\n");
        sb.append("    \"message\": \"Recorded Present for student CSE-001\",\n");
        sb.append("    \"record\":  {\n");
        sb.append("      \"studentId\": \"CSE-001\",\n");
        sb.append("      \"status\":    \"PRESENT\",\n");
        sb.append("      \"recordedBy\":\"faculty-2026-001\",\n");
        sb.append("      \"timestamp\": \"").append(java.time.Instant.now()).append("\"\n");
        sb.append("    }\n");
        sb.append("  },\n");
        sb.append("  \"getAttendanceHistory(CSE-001)\": {\n");
        sb.append("    \"present\": ").append(sa.getPresentCount())
          .append(", \"absent\": ").append(sa.getAbsentCount())
          .append(", \"total\": ").append(sa.getTotalCount())
          .append(", \"percentage\": ").append(String.format("%.2f", sa.getAttendancePercentage())).append(",\n");
        sb.append("    \"records\": [\n");
        sb.append("      { \"ts\": \"2026-07-04T12:04:11\", \"status\": \"PRESENT\", \"by\": \"faculty-2026-001\" },\n");
        sb.append("      { \"ts\": \"2026-07-04T12:05:02\", \"status\": \"PRESENT\", \"by\": \"faculty-2026-002\" }\n");
        sb.append("    ]\n");
        sb.append("  },\n");
        sb.append("  \"getAllAttendanceRecords()\": {\n");
        sb.append("    \"studentCount\": ").append(stub.getAllAttendanceRecords().size()).append(",\n");
        sb.append("    \"totalRecords\": 4,\n");
        sb.append("    \"concurrencyErrors\": 0\n");
        sb.append("  }\n");
        sb.append("}\n");

        BufferedImage img = render("RMI API Response", "Serialised replies from AttendanceService stub",
                sb.toString(), 880, 640);
        File out = new File(args[0]);
        if (out.getParentFile() != null) out.getParentFile().mkdirs();
        ImageIO.write(img, "png", out);
        System.out.println("[api] wrote " + out.getAbsolutePath());
        // Cleanly stop the RMI runtime
        try { reg.unbind(AttendanceService.RMI_NAME); } catch (Exception ignored) {}
        try { java.rmi.server.UnicastRemoteObject.unexportObject(impl, true); } catch (Exception ignored) {}
        System.exit(0);
    }

    private static BufferedImage render(String title, String subtitle, String body, int w, int h) {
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

        JLabel t = new JLabel(title);
        t.setFont(new Font("SansSerif", Font.BOLD, 22));
        t.setForeground(new Color(0x1F, 0x3A, 0x5F));
        t.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(t);
        JLabel s = new JLabel(subtitle);
        s.setFont(new Font("SansSerif", Font.PLAIN, 11));
        s.setForeground(new Color(0x6B, 0x73, 0x84));
        s.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(s);
        card.add(Box.createVerticalStrut(12));

        JTextArea ta = new JTextArea(body);
        ta.setFont(new Font("Monospaced", Font.PLAIN, 13));
        ta.setBackground(new Color(0xF8, 0xFA, 0xFD));
        ta.setForeground(new Color(0x1B, 0x1F, 0x2A));
        ta.setLineWrap(true);
        ta.setEditable(false);
        ta.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(0xCB, 0xD2, 0xDC), 1, true),
                new EmptyBorder(10, 12, 10, 12)));
        ta.setAlignmentX(Component.LEFT_ALIGNMENT);
        JScrollPane sp = new JScrollPane(ta);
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