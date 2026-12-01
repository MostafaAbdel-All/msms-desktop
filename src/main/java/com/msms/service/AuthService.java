package com.msms.service;

import com.msms.model.User;

public class AuthService {

    private static User currentUser;

    public static boolean login(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            return false;
        }

        // TODO: Replace this temporary check with UserDAO.findByUsernameAndPassword(username.trim(), password)
        if ("admin".equals(username.trim()) && "admin123".equals(password)) {
            currentUser = new User(1, "admin", password, "ADMIN");
            return true;
        }

        return false;
    }

    public static void logout() {
        currentUser = null;
    }

    public static User getCurrentUser() {
        return currentUser;
    }

    public static boolean isLoggedIn() {
        return currentUser != null;
    }

    public static boolean hasRole(String role) {
        if (currentUser == null || currentUser.getRole() == null || role == null) {
            return false;
        }
        return currentUser.getRole().equalsIgnoreCase(role);
    }

    public static boolean isAdmin() {
        return hasRole("ADMIN");
    }

    public static boolean isAccountant() {
        return hasRole("ACCOUNTANT");
    }

    public static boolean isSupervisor() {
        return hasRole("SUPERVISOR");
    }
}