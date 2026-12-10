package com.msms.model;

/**
 * users table: id, username, password, role (+ full_name, is_active used by UserDAO / login).
 * Roles: ADMIN, ACCOUNTANT, SUPERVISOR
 */
public class User {
    private int id;
    private String username;
    private String password;
    private String fullName;   // full_name
    private String role;       // ADMIN, ACCOUNTANT, SUPERVISOR
    private boolean active = true; // is_active

    public User() {}

    public User(int id, String username, String password, String role) {
        this(id, username, password, null, role, true);
    }

    public User(int id, String username, String password, String fullName, String role, boolean active) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.fullName = fullName;
        this.role = role;
        this.active = active;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    @Override
    public String toString() {
        // password is intentionally not printed
        return "User{id=" + id + ", username='" + username + "', fullName='" + fullName
                + "', role='" + role + "', active=" + active + "}";
    }
}
