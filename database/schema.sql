PRAGMA foreign_keys = ON;

-- 1. Factories Table
CREATE TABLE IF NOT EXISTS factories (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    factory_name TEXT NOT NULL,
    contact_person TEXT,
    phone TEXT,
    location TEXT,
    supply_rate REAL NOT NULL DEFAULT 0.0
);

-- 2. Workers Table
CREATE TABLE IF NOT EXISTS workers (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    full_name TEXT NOT NULL,
    national_id TEXT UNIQUE NOT NULL,
    phone TEXT,
    job_title TEXT,
    daily_wage REAL NOT NULL DEFAULT 0.0
);

-- 3. Daily Attendance Table
CREATE TABLE IF NOT EXISTS daily_attendance (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    worker_id INTEGER NOT NULL,
    factory_id INTEGER NOT NULL,
    work_date TEXT NOT NULL,
    hours_worked REAL NOT NULL DEFAULT 8.0,
    status TEXT NOT NULL DEFAULT 'PRESENT',
    FOREIGN KEY (worker_id) REFERENCES workers(id) ON DELETE CASCADE,
    FOREIGN KEY (factory_id) REFERENCES factories(id) ON DELETE CASCADE
);

-- 4. Transport Routes Table
CREATE TABLE IF NOT EXISTS transport_routes (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    route_name TEXT NOT NULL,
    driver_name TEXT,
    phone TEXT,
    vehicle_cost_per_trip REAL NOT NULL DEFAULT 0.0
);

-- 5. Advances & Payroll Table
CREATE TABLE IF NOT EXISTS advances_and_payroll (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    worker_id INTEGER NOT NULL,
    advance_amount REAL NOT NULL DEFAULT 0.0,
    deduction_date TEXT NOT NULL,
    net_salary REAL NOT NULL DEFAULT 0.0,
    FOREIGN KEY (worker_id) REFERENCES workers(id) ON DELETE CASCADE
);

-- 6. Users Table (Role-Based Authentication)
CREATE TABLE IF NOT EXISTS users (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    username TEXT UNIQUE NOT NULL,
    password TEXT NOT NULL,
    full_name TEXT,
    role TEXT NOT NULL DEFAULT 'SUPERVISOR',
    is_active INTEGER NOT NULL DEFAULT 1
);

-- Default Admin Account
INSERT OR IGNORE INTO users (username, password, full_name, role, is_active)
VALUES ('admin', 'admin123', 'مدير النظام', 'ADMIN', 1);