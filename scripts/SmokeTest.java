package com.attendance.smoketest;

import com.attendance.common.AttendanceService;
import com.attendance.common.AttendanceStatus;
import com.attendance.common.StudentAttendance;

import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Headless smoke test that exercises the entire RMI stack - registry,
 * service binding, concurrent mark/retrieval, percentage calculation and the
 * "view all records" endpoint.
 *
 * <p>Not part of the production sources; intended for the developer to
 * verify the build before launching the GUI. Invoke via:</p>
 *
 * <pre>
 *   java -cp build/classes com.attendance.smoketest.SmokeTest
 * </pre>
 */
public final class SmokeTest {

    private SmokeTest() { }

    public static void main(String[] args) throws Exception {
        Registry registry = LocateRegistry.createRegistry(1099);
        com.attendance.server.AttendanceDatabase db =
                new com.attendance.server.AttendanceDatabase();
        com.attendance.server.AttendanceServiceImpl svc =
                new com.attendance.server.AttendanceServiceImpl(
                        db, "smoke-test-server");
        registry.rebind(AttendanceService.RMI_NAME, svc);
        System.out.println("[smoke] registry up, service bound");

        AttendanceService a = (AttendanceService) registry.lookup(AttendanceService.RMI_NAME);
        AttendanceService b = (AttendanceService) registry.lookup(AttendanceService.RMI_NAME);

        // serial sanity checks
        assertContains("[smoke] basic mark/ping",
                "CSE-001",
                a.markAttendance("CSE-001", AttendanceStatus.PRESENT, "faculty-A"));
        assertContains("[smoke] second mark for same student",
                "CSE-001",
                a.markAttendance("CSE-001", AttendanceStatus.ABSENT, "faculty-B"));

        StudentAttendance hist = a.getAttendanceHistory("CSE-001");
        assertEquals("[smoke] history size 2", 2, hist.getRecords().size());
        assertEquals("[smoke] present count 1", 1, hist.getPresentCount());
        assertEquals("[smoke] absent count 1",  1, hist.getAbsentCount());
        assertEquals("[smoke] percentage 50",   50.0, hist.getAttendancePercentage(), 0.01);

        // concurrent stress test - 5 clients x 50 marks each => 250 ops, no duplicates
        int workerCount = 5;
        int opsPerWorker = 50;
        ExecutorService pool = Executors.newFixedThreadPool(workerCount);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done  = new CountDownLatch(workerCount);
        AtomicInteger errors = new AtomicInteger();
        for (int w = 0; w < workerCount; w++) {
            final int id = w;
            pool.submit(() -> {
                try {
                    start.await();
                    AttendanceService stub = (id % 2 == 0) ? a : b;
                    for (int i = 0; i < opsPerWorker; i++) {
                        stub.markAttendance("STU-" + id,
                                (i % 2 == 0)
                                        ? AttendanceStatus.PRESENT
                                        : AttendanceStatus.ABSENT,
                                "client-" + id);
                    }
                } catch (Exception e) {
                    errors.incrementAndGet();
                    e.printStackTrace();
                } finally {
                    done.countDown();
                }
            });
        }
        start.countDown();
        done.await();
        pool.shutdown();

        List<StudentAttendance> all = a.getAllAttendanceRecords();

        long stuCount = all.stream()
                .filter(sa -> sa.getStudentId().startsWith("STU-"))
                .count();
        assertEquals("[smoke] total students tracked >= workerCount",
                workerCount, (int) stuCount);

        long expectedTotal = (long) workerCount * opsPerWorker;
        long actualTotal = all.stream()
                .filter(sa -> sa.getStudentId().startsWith("STU-"))
                .mapToLong(StudentAttendance::getTotalCount).sum();
        assertEquals("[smoke] total attendance records = workers*ops",
                expectedTotal, actualTotal);
        assertEquals("[smoke] concurrency errors == 0", 0, errors.get());

        long pctFor000 = (long) a.getAttendancePercentage("STU-0");
        System.out.println("[smoke] STU-0 attendance percentage = " + pctFor000);

        System.out.println("[smoke] ALL CHECKS PASSED");
        System.exit(0);
    }

    private static void assertEquals(String label, Object expected, Object actual) {
        if (!(expected == null ? actual == null : expected.equals(actual))) {
            throw new AssertionError(label + " -> expected=" + expected + ", actual=" + actual);
        }
        System.out.println(label + " [OK]");
    }

    private static void assertContains(String label, String fragment, String value) {
        if (value == null || !value.contains(fragment)) {
            throw new AssertionError(label + " -> expected to contain '" + fragment + "', actual='" + value + "'");
        }
        System.out.println(label + " [OK] -> " + value);
    }

    private static void assertEquals(String label, long expected, long actual) {
        if (expected != actual) {
            throw new AssertionError(label + " -> expected=" + expected + ", actual=" + actual);
        }
        System.out.println(label + " [OK]");
    }

    private static void assertEquals(String label, double expected, double actual, double eps) {
        if (Math.abs(expected - actual) > eps) {
            throw new AssertionError(label + " -> expected=" + expected + ", actual=" + actual);
        }
        System.out.println(label + " [OK]");
    }
}
