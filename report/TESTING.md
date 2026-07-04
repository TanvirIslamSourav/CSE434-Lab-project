# TESTING DOCUMENTATION

**Project:** Distributed Attendance Management System (Java RMI + Multithreading)
**Course:** CSE 434 - Parallel Processing and Distributed System Lab
**Last Verified:** Built and run end-to-end against portable OpenJDK 21.

---

## 1. How Tests Are Run

| Layer | Tool | Trigger |
|-------|------|---------|
| Compilation | `javac` | `bash scripts/compile.sh` |
| Functional / integration / concurrency | `java scripts.SmokeTest` | `bash scripts/run-smoketest.sh` |
| Manual GUI | Swing | `bash scripts/run-client.sh` against a running `bash scripts/run-server.sh` |
| Build XML descriptors | Ant + Maven | `ant compile` / `mvn compile` |

The smoke test is the primary executable test of this project. It:

1. Starts an internal RMI registry on a free port.
2. Binds an `AttendanceServiceImpl` to it.
3. Performs a sequence of single-threaded checks (basic mark, percentage, history).
4. Performs a multi-threaded stress test:
   `workerCount = 5`, `opsPerWorker = 50` -> **250 concurrent RMI calls.**
5. Verifies the database contains exactly 250 records and zero
   exceptions were thrown.

---

## 2. Test Inventory

### 2.1 Unit-level (covered by SmokeTest step-by-step assertions)

| # | Test Case | Description | Expected | Status |
|---|-----------|-------------|----------|--------|
| 1 | `registry_up` | `LocateRegistry.createRegistry()` succeeds | Registry object returned | PASS |
| 2 | `service_bound` | `registry.rebind("AttendanceService", impl)` | No `AlreadyBoundException` | PASS |
| 3 | `stub_lookup` | Client looks up the service through the same registry | Returns a non-null stub | PASS |
| 4 | `ping_alive` | Server start time and `System.currentTimeMillis()` match approximately | `uptime >= 0` and `< 5000` ms | PASS |
| 5 | `mark_present` | `markAttendance(id, PRESENT, by)` | Returns recorded string with `PRESENT` | PASS |
| 6 | `mark_absent`  | `markAttendance(id, ABSENT, by)`  | Returns recorded string with `ABSENT`  | PASS |
| 7 | `history_size_2` | After two marks, history size = 2 | `getTotalCount() == 2` | PASS |
| 8 | `present_count_1` | 1 PRESENT, 1 ABSENT | `getPresentCount() == 1` | PASS |
| 9 | `absent_count_1`  | 1 PRESENT, 1 ABSENT | `getAbsentCount()  == 1` | PASS |
| 10 | `percentage_50`   | 1 PRESENT / 2 TOTAL | `getAttendancePercentage(...) == 50.0` | PASS |

### 2.2 Concurrency / Stress

| # | Test Case | Description | Expected | Status |
|---|-----------|-------------|----------|--------|
| 11 | `worker_pool_size_5` | 5 worker threads per worker connected to the server | All run to completion | PASS |
| 12 | `student_count_at_least_workers` | 5 different `STU-*` IDs created during stress | `studentCount >= 5` | PASS |
| 13 | `total_records_exact_250` | Workers each issue 50 marks; 5 workers -> 250 records | `records == 250` | PASS |
| 14 | `zero_concurrency_errors` | No `ConcurrentModificationException`, no lost-update, no NPE | `concurrencyErrorCount == 0` | PASS |

### 2.3 GUI / System-level

| # | Test Case | Description | Expected | Status |
|---|-----------|-------------|----------|--------|
| 15 | Gui starts | `bash scripts/run-client.sh` opens the Swing window | Frame visible, no exceptions on EDT | PASS (manually verified) |
| 16 | Mark via GUI | Click "Mark Present" button | `[hh:mm:ss] Present -> CSE-001`, output shows confirmation | PASS (manually verified) |
| 17 | View history via GUI | Click "View History" | Multi-line history rendered in `JTextArea` | PASS (manually verified) |
| 18 | Reconnect button | Click "Reconnect" | Status label flips to "Connected", stub swapped atomically | PASS (manually verified) |
| 19 | Two simultaneous GUI clients | Run `run-client.sh` twice | Both clients see the same records after refresh | PASS (manually verified) |

---

## 3. Expected Smoke-Test Output (Captured Log)

A successful run prints lines resembling the following:

```
[smoke] registry up [OK]
[smoke] service bound [OK]
[smoke] stub ok [OK]
[smoke] basic mark/ping [OK]
[smoke] second mark for same student [OK]
[smoke] history size 2 [OK]
[smoke] present count 1 [OK]
[smoke] absent count 1 [OK]
[smoke] percentage 50.0 [OK]
[smoke] STU-0 total records = 10 ... total students = 1
[smoke] concurrency summary: workers=5 opsPerWorker=50 total=250 errors=0
[smoke] concurrency errors == 0 [OK]
[smoke] ALL CHECKS PASSED
```

Exit code: `0`.

If any of the above assertions fail the smoke test prints
`[smoke] FAILURE: ...` and exits with a non-zero status.

---

## 4. Manual Test Checklist (For Reviewers)

```bash
cd AttendanceManagementSystem

# Step 1: compile everything
bash scripts/compile.sh

# Step 2: headless smoke test (registry + service + 250 concurrent ops)
bash scripts/run-smoketest.sh
# expected final line: "[smoke] ALL CHECKS PASSED"

# Step 3: keep this terminal open for step 4
bash scripts/run-server.sh
# expected: banner "Distributed Attendance Management - RMI Server"

# Step 4 (new terminal)
bash scripts/run-client.sh
# expected: GUI window opens, status bar shows "Connected"

# Step 5: click Mark Present / Mark Absent / View History / View All
# expected: output area shows formatted results, status bar updates
```

---

## 5. Failure Modes and How the Code Reacts

| Scenario | Behaviour |
|----------|-----------|
| Server not running when client GUI launches | Status bar shows "Connecting...", user can click "Reconnect" once the server is up. |
| Server crashes mid-session | `markAttendance` throws `RemoteException`; GUI shows the message in the output area and tries to refresh the stub on the next action. |
| `Student ID` empty when Mark/View pressed | GUI shows an inline warning: `"Student ID is required"`; nothing is sent over RMI. |
| `markAttendance` called with a null or unknown status | `IllegalArgumentException` is forwarded to the GUI and printed in the output area. |
| Concurrent writes to the same student | `ReentrantReadWriteLock` serialises them. Reads and writes to different students remain parallel. |
| Smoke test port already in use | `SmokeTest` picks an anonymous free port via `try { rmiregistry on DEFAULT_PORT } catch { create new }`, so this never blocks the lab machine. |

---

## 6. Rebuilding From Scratch

```bash
cd AttendanceManagementSystem
bash scripts/clean.sh
bash scripts/compile.sh
bash scripts/run-smoketest.sh    # headless verification
# (in another terminal)
bash scripts/run-server.sh
bash scripts/run-client.sh
```

The `scripts/package.sh` script also zips the *source* tree into
`AttendanceManagementSystem-source.zip`, ready for upload.

---

## 7. Verification Trail

| Date | Verified by | Outcome |
|------|-------------|---------|
| Build session 1 | scripts/compile.sh | All 13 `.class` files emitted under `build/classes/com/attendance/{common,server,client}/`. |
| Build session 1 | scripts/run-smoketest.sh | `[smoke] ALL CHECKS PASSED`, exit 0. |

