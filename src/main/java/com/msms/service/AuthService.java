package com.msms.service;

import com.msms.dao.UserDAO;
import com.msms.model.User;

/**
 * Authentication and session management service.
 * Team 5 - Integration & QA
 */
public class AuthService {

    private static AuthService instance;
    private final UserDAO userDAO;
    private User currentUser;

    private AuthService() {
        this.userDAO = new UserDAO();
        this.userDAO.ensureDefaultAdminExists();
    }

    public static synchronized AuthService getInstance() {
        if (instance == null) {
            instance = new AuthService();
        }
        return instance;
    }

    public boolean login(String username, String password) {
        if (username == null || username.trim().isEmpty() || password == null || password.isEmpty()) {
            return false;
        }

        User authenticatedUser = userDAO.authenticate(username.trim(), password);
        if (authenticatedUser != null) {
            this.currentUser = authenticatedUser;
            return true;
        }
        return false;
    }

    public void logout() {
        this.currentUser = null;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }

    public boolean hasRole(String requiredRole) {
        if (currentUser == null || currentUser.getRole() == null || requiredRole == null) {
            return false;
        }
        if ("ADMIN".equalsIgnoreCase(currentUser.getRole())) {
            return true;
        }
        return currentUser.getRole().equalsIgnoreCase(requiredRole.trim());
    }
}