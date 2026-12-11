# MSMS — Masr Supply Management System

**MSMS** is a standalone desktop application built with **Java 25**, **JavaFX**, and **SQLite**, engineered to streamline operations for labor supply and contracting agencies. It provides end-to-end management of daily worker attendance, factory contracts, transport routes, payroll and cash advances, factory invoicing, net profit tracking, and role-based access control.

---

## Key Features

* **Executive Dashboard:** Real-time operational overview displaying key performance indicators (KPIs), active workforce count, daily attendance metrics, and contracted factories.
* **Daily Attendance Tracking:** Individual and bulk attendance logging with support for overtime hours, shift assignments, factory allocation, and transport route tracking.
* **Workforce Directory:** Centralized worker profiles including personal details, daily wage rates, default transport routes, and active/inactive status management.
* **Factory Management:** Comprehensive registry of client factories, agreed daily supply billing rates, locations, and contact records.
* **Transport Route Management:** Configuration of pickup points, routes, and daily transport costs integrated directly into attendance and profit calculations.
* **Payroll & Advances:** Automated wage computation based on verified attendance days and overtime hours, with automatic deduction of cash advances to generate accurate net payouts.
* **Billing & Profit Analytics:** Automated client invoice generation based on actual supplied manpower, calculating net profit by offsetting labor wages and transport expenses against factory revenue.
* **Security & Access Control:** Secure authentication system with role-based permissions (`ADMIN` and standard operators).
* **Standalone Windows Distribution (`MSMS.exe`):** Self-contained native Windows application packaged via `jpackage` with an embedded Java 25 runtime—requiring zero external dependencies or terminal windows on client machines.

---

## Tech Stack

| Layer / Component | Technology |
| :--- | :--- |
| **Language** | Java 25 (Eclipse Adoptium / Temurin JDK 25) |
| **UI Framework** | JavaFX (9 FXML Views + Custom CSS styling via `styles.css`) |
| **Database** | SQLite (`database/msms.db`) via SQLite JDBC |
| **Architecture** | Layered Architecture (`Model` — `DAO` — `Service` — `Controller`) |
| **Build & Dependency Management** | Apache Maven (`pom.xml`) & PowerShell Automation |
| **Native Packaging** | `jpackage` (`MSMS.exe` app-image with bundled runtime) |

---

## UI Views & Controllers Mapping

| Module | FXML View (`src/main/resources/fxml/`) | Controller (`com.msms.controller`) | Primary Responsibility |
| :--- | :--- | :--- | :--- |
| **Authentication** | `login.fxml` | `LoginController.java` | User sign-in, session initialization, and role verification |
| **Main Dashboard** | `dashboard.fxml` | `DashboardController.java` | Real-time KPIs, summary analytics, and navigation hub |
| **Daily Attendance** | `attendance.fxml` | `AttendanceController.java` | Daily/bulk attendance logging, overtime hours, and shift tracking |
| **Workforce Directory** | `workers.fxml` | `WorkerController.java` | Worker profiles, wage rates, and active/inactive status management |
| **Factories** | `factories.fxml` | `FactoryController.java` | Client factory registry, contract pricing, and contact records |
| **Transport Routes** | `transport.fxml` | `TransportController.java` | Pickup points, route definitions, and daily transport expenses |
| **Payroll & Advances** | `payroll.fxml` | `PayrollController.java` | Cash advances tracking, wage calculation, and net salary payouts |
| **Billing & Profits** | `billing.fxml` | `BillingController.java` | Client invoicing, revenue tracking, and net profit calculation |
| **Security & Users** | `security.fxml` | `SecurityController.java` | System user accounts, password updates, and access control |

---

## Project Architecture

```text
msms-solo/
├── database/
│   ├── msms.db                  # Operational SQLite database
│   └── schema.sql               # Database schema, indexes, and seed data
├── db_backup/                   # Automated pre-build and pre-update database backups
├── backups/                     # In-app backup directory
├── src/main/
│   ├── java/com/msms/
│   │   ├── app/                 # Application bootstrap & scene routing (Launcher, Main, SceneManager)
│   │   ├── config/              # Dynamic SQLite path resolution & connection management (DatabaseConnection)
│   │   ├── model/               # Domain entities (User, Worker, Factory, TransportRoute, DailyAttendance, AdvanceAndPayroll)
│   │   ├── dao/                 # Data Access Objects & parameterized SQL queries
│   │   ├── service/             # Business logic & financial calculations (Auth, Attendance, Payroll, Billing)
│   │   └── controller/          # JavaFX FXML controllers (9 UI modules)
│   └── resources/
│       ├── css/
│       │   └── styles.css       # Unified application stylesheet
│       ├── fxml/
│       │   ├── login.fxml       # Login screen
│       │   ├── dashboard.fxml   # Executive dashboard & navigation
│       │   ├── attendance.fxml  # Daily attendance & overtime management
│       │   ├── workers.fxml     # Workforce directory & wage settings
│       │   ├── factories.fxml   # Client factories & billing rates
│       │   ├── transport.fxml   # Transport routes & daily costs
│       │   ├── payroll.fxml     # Payroll processing & cash advances
│       │   ├── billing.fxml     # Client invoicing & net profit reports
│       │   └── security.fxml    # User roles & security management
│       └── images/
│           ├── msms-logo.png    # Application branding logo
│           └── msms-icon.ico    # Native Windows executable icon
├── pom.xml                      # Maven project configuration
├── package-exe.ps1              # jpackage native Windows packaging script
├── build-sync-exe.ps1           # Clean compile, resource sync & executable build script
└── update-client.ps1            # Safe client deployment script preserving existing data
```

---

## Getting Started

### Prerequisites (Development)
* **JDK 25** (Eclipse Adoptium / Temurin recommended)
* **Apache Maven 3.9+** (or compatible IDE such as VS Code / IntelliJ IDEA with JavaFX support)

### Running from Source / IDE
* **Main Entry Point:** `com.msms.app.Launcher`
* **Using Maven:**
  ```bash
  mvn clean javafx:run
  ```

### Building & Packaging (`MSMS.exe`)
To compile the latest source code, bundle resources, and generate a standalone Windows executable, run the clean build and packaging pipeline from the project root:

```powershell
.\build-sync-exe.ps1
```

The self-contained distribution will be generated at `target\dist\MSMS`:
* `MSMS.exe` — Native Windows GUI launcher (no console window).
* `app/` — Compiled `msms-desktop.jar`, third-party dependencies, and `MSMS.cfg`.
* `runtime/` — Embedded custom Java 25 runtime image.
* `database/msms.db` — Local SQLite database.

> **Deployment Note:** Always keep `MSMS.exe` inside the `MSMS` directory alongside `app`, `runtime`, and `database`. To create a desktop shortcut, right-click `MSMS.exe` and select **Send to → Desktop (create shortcut)**.

---

## Client Updates & Data Safety

* **Automatic Initialization:** `DatabaseConnection` automatically resolves `database/msms.db` relative to the executable or project root. If no database file exists on first launch, it initializes all required tables from `database/schema.sql`.
* **Zero-Data-Loss Upgrades:** When deploying an updated version to a client machine:
  1. Back up the client's existing `database/msms.db`.
  2. Replace `MSMS.exe`, `app/`, and `runtime/` with the newly built artifacts (or run `update-client.ps1`).
  3. Preserve the client's `database/` folder intact.