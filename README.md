# Masr Supply Management System (MSMS)

## Project Overview
**MSMS** is a Java 25 & JavaFX desktop application backed by a local **SQLite** database using the **DAO (Data Access Object)** architectural pattern. It is designed for labor supply and contracting companies to manage workforce distribution across manufacturing factories, track daily attendance, calculate payroll and advances, generate factory invoices, and monitor transportation profitability offline.

## Tech Stack & Architecture
- **Language & GUI:** Java 25 + JavaFX (JDK 25 required to build and run)
- **Database:** Local SQLite (`msms.db`) for offline reliability & easy backup
- **Design Pattern:** DAO Pattern + Service Layer + MVC/FXML Controllers
- **Security:** Role-Based Authentication (`ADMIN`, `ACCOUNTANT`, `SUPERVISOR`)

## Core Modules
1. **Factory Management (`factories`):** Factory profiles, contact info, and supply rates.
2. **Worker Directory (`workers`):** Worker details, national IDs, job titles, and base daily wages.
3. **Daily Allocation & Attendance (`daily_attendance`):** Assigning workers to factories and tracking work/overtime hours.
4. **Payroll & Financials (`advances_and_payroll`):** Cash advances, deductions, net salaries, and factory invoices.
5. **Transportation Tracking (`transport_routes`):** Route logistics and trip costs to calculate net factory profitability.

## Project Structure
```text
src/main/java/com/msms/
├── app/         -> Main entry point & SceneManager
├── config/      -> SQLite DatabaseConnection & Backup utility
├── model/       -> Data models (Factory, Worker, DailyAttendance, TransportRoute, AdvanceAndPayroll, User)
├── dao/         -> Data Access Objects (CRUD operations)
├── service/     -> Business logic (Attendance, Payroll, Billing, Auth)
└── controller/  -> JavaFX UI Controllers