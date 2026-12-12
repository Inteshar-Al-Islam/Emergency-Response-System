package com.emergency.security;

import com.emergency.model.entity.User;
import com.emergency.model.enums.RoleType;
import java.util.Optional;

/**
 * Tracks the currently authenticated desktop session and clears it on logout.
 */
public class SessionContext {

    private User currentUser;

    public synchronized void startSession(User user) {
        this.currentUser = user;
    }

    public synchronized void clear() {
        this.currentUser = null;
    }

    public synchronized boolean isAuthenticated() {
        return currentUser != null;
    }

    public synchronized Optional<User> getCurrentUser() {
        return Optional.ofNullable(currentUser);
    }

    public synchronized RoleType getCurrentRole() {
        return currentUser != null ? currentUser.getRoleType() : null;
    }
}
