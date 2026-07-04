# Distributed Attendance Management System

> A networked, multithreaded attendance tracker built with **Java RMI** and a
> **Swing** desktop client. Faculty members can mark Present/Absent, view the
> full history of a student, compute attendance percentages, and inspect every
> record currently held by the server - all from remote machines with the
> same shared view of the data.

---

## 1. Project Description

The university needs a *distributed* attendance management system where
several faculty members update and query student attendance from
independent machines. The application is intentionally built on Java
**Remote Method Invocation (RMI)** so that the client GUI never holds
business state - the server is the single source of truth, exposes one
remote interface (`AttendanceService`), and is engineered to serve many
clients concurrently without race conditions or data corruption.

Highlights:

* **Remote method invocation** through `rmiregistry` (port 1099 by default).
* **Multithreaded server** - RMI uses its own thread pool, the database is
  fully thread-safe.
* **Shared, in-memory database** - one `AttendanceDatabase` instance per JVM,
  backed by `ConcurrentHashMap` + per-student `ReentrantReadWriteLock`.
* **Professional Swing GUI** - cleanly laid out, status bar, connection
  indicator, friendly error dialogs.
* **Headless smoke test** - exercises every remote call plus a 250-record
  concurrency stress test.

---

## 2. Features

| # | Feature | How it works |
|---|---------|--------------|
| 1 | **Mark attendance** | `markAttendance(id, status, recordedBy)` appends a record atomically. |
| 2 | **View history** | `getAttendanceHistory(id)` returns an immutable `StudentAttendance` snapshot. |
| 3 | **Attendance %** | `getAttendancePercentage(id)` computed server-side, returns `[0,100]`. |
| 4 | **View all records** | `getAllAttendanceRecords()` returns a snapshot of every student. |
| 5 | **Shared data** | One `AttendanceDatabase` shared across every remote call. |
| 6 | **Concurrency** | `ConcurrentHashMap` + per-student `ReentrantReadWriteLock`. |

---

## 3. Requirements

* **JDK 17** or later (tested with OpenJDK 21).
* No third-party libraries - the project uses only the JDK.
* Optional: **PlantUML** and **Mermaid CLI** for rendering diagrams.

---

## 4. Folder Structure

```
AttendanceManagementSystem/
|
|-- common/        # shared types (remote interface, DTOs, enums)
|   |-- AttendanceService.java
|   |-- AttendanceStatus.java
|   |-- AttendanceRecord.java
|   `-- StudentAttendance.java
|
|-- server/        # RMI server-side implementation
|   |-- AttendanceServer.java
|   |-- AttendanceServiceImpl.java
|   |-- AttendanceDatabase.java
|   `-- ServerLauncher.java
|
|-- client/        # Swing client + RMI proxy
|   |-- AttendanceClient.java
|   |-- AttendanceGUI.java
|   `-- ClientLauncher.java
|
|-- scripts/       # developer scripts and headless smoke test
|   |-- compile.sh
|   |-- run-server.sh
|   |-- run-client.sh
|   |-- run-smoketest.sh
|   |-- clean.sh
|   |-- package.sh
|   `-- SmokeTest.java
|
|-- resources/     # icons and static assets
|
|-- report/        # documentation + UML diagrams
|   `-- diagrams/
|       |-- class-diagram.puml
|       |-- class-diagram.mmd
|       |-- sequence-diagram.puml
|       |-- sequence-diagram.mmd
|       |-- flowchart.mmd
|       |-- diagrams-ascii.txt
|       `-- README.txt
|
|-- README.md
|-- Lab_Report.md
|-- build.xml      # Ant build
|-- pom.xml        # Maven descriptor
`-- .gitignore
```

---

## 5. Installation

```bash
git clone <your repo>           # or unzip the submission archive
cd AttendanceManagementSystem

# compile (creates build/classes/)
bash scripts/compile.sh
```

> Compiling the project only needs the JDK - no Maven/Ant is required.

---

## 6. Compile Commands

| Tool | Command |
|------|---------|
| Shell | `bash scripts/compile.sh` |
| Ant   | `ant compile` |
| Maven | `mvn compile` |
| Plain | `javac -d build/classes common/*.java server/*.java client/*.java` |

---

## 7. Run the Server

```bash
bash scripts/run-server.sh
# or
java -cp build/classes com.attendance.server.ServerLauncher
```

Optional overrides:

| Env var      | Default                       | Meaning |
|--------------|-------------------------------|---------|
| `RMI_PORT`   | `1099`                        | Registry TCP port |
| `SERVER_NAME`| `University Attendance Server`| Shown in the client banner |

The server prints a banner like:

```
=================================================
  Distributed Attendance Management - RMI Server
-------------------------------------------------
  Server Name : University Attendance Server
  Registry On : 1099
  Binding    : AttendanceService
=================================================
Server is running. Press Ctrl+C to stop.
```

---

## 8. Run the Client

```bash
bash scripts/run-client.sh
# or
java -cp build/classes com.attendance.client.ClientLauncher
```

Optional overrides:

| Env var      | Default      | Meaning |
|--------------|--------------|---------|
| `RMI_HOST`   | `localhost`  | Registry host |
| `RMI_PORT`   | `1099`       | Registry port |
| `CLIENT_TAG` | `faculty-$(hostname)` | Stored on every record |

The Swing GUI provides:

* Student ID textbox
* **Mark PRESENT** button (green)
* **Mark ABSENT** button (red)
* **View History** button (cyan)
* **Percentage** button (blue)
* **View ALL** button (gray)
* **Reconnect** button (dark)
* Large output area
* Status bar with friendly feedback
* Connection indicator

---

## 9. Screenshots Section

| Screenshot | Description |
|------------|-------------|
| ![Server Console](report/diagrams/screenshots/server-startup.png) | Server boot banner. |
| ![GUI Empty](report/diagrams/screenshots/client-empty.png) | Client GUI on first launch. |
| ![GUI Marked](report/diagrams/screenshots/client-after-actions.png) | After marking attendance for several students. |
| ![Multiple Clients](report/diagrams/screenshots/two-clients.png) | Two concurrent clients observing the same data. |

> Replace the placeholder PNGs in `report/diagrams/screenshots/` with real
> captures before submission.

---

## 10. Technologies Used

| Layer | Technology |
|-------|------------|
| Language | Java 17+ |
| RPC / Middleware | Java RMI (`java.rmi.*`) |
| Service registry | `rmiregistry` |
| Concurrency | `ConcurrentHashMap`, `ReentrantReadWriteLock`, RMI worker pool |
| GUI | Java Swing (`javax.swing.*`), GridBagLayout |
| Build | Plain `javac`, Ant (`build.xml`), Maven (`pom.xml`) |
| Diagrams | PlantUML + Mermaid |

---

## 11. Testing

```bash
bash scripts/run-smoketest.sh
```

The smoke test:

1. Boots an in-process RMI registry.
2. Exports the real `AttendanceServiceImpl` implementation.
3. Marks attendance for one student (twice), then queries history + %.
4. Spawns **5 worker threads**, each performing **50 marks**
   (250 RMI calls in total, no duplicates, no errors).
5. Confirms the global record count equals the expected total.
6. Confirms **0** concurrency errors.

Expected output:

```
[smoke] registry up, service bound
[smoke] basic mark/ping [OK] -> Recorded Present for student CSE-001 ...
[smoke] second mark for same student [OK] -> Recorded Absent for student CSE-001 ...
[smoke] history size 2 [OK]
[smoke] present count 1 [OK]
[smoke] absent count 1 [OK]
[smoke] percentage 50 [OK]
[smoke] total students tracked >= workerCount [OK]
[smoke] total attendance records = workers*ops [OK]
[smoke] concurrency errors == 0 [OK]
[smoke] STU-0 attendance percentage = 50
[smoke] ALL CHECKS PASSED
```

Detailed testing notes live in `report/TESTING.md`.

---

## 12. Future Improvements

* Persist attendance records to a relational database (JDBC + PostgreSQL).
* Add faculty authentication (RMI + JAAS or TLS).
* Replace Swing with a web front-end (Spring Boot + REST on top of RMI).
* Richer reporting: per-section, per-date-range attendance percentages.
* Containerise the server (`Dockerfile`) and orchestrate clients via Docker.
* Add JUnit 5 test suites and an integration pipeline (GitHub Actions).

---

## 13. License

This is an academic submission. Treat it as **MIT** for personal/learning
use unless your university specifies otherwise.

---

## 14. Author

Prepared for **CSE 434 - Parallel Processing and Distributed System Lab**.

* Course: Parallel Processing and Distributed System Lab (Java RMI & Multithreading)
* Project: Distributed Attendance Management System
* Author: Student submission (your name and ID)
* Year: 2026
