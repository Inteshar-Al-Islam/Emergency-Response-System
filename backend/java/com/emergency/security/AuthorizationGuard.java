package com.emergency.security;

import com.emergency.exception.AuthenticationException;
import com.emergency.exception.AuthorizationException;
import com.emergency.model.entity.User;
import com.emergency.model.enums.AccountStatus;
import com.emergency.model.enums.RoleType;
import java.util.Arrays;

/**
 * Centralized service-layer authorization guard. UI hiding alone is never relied upon.
 */
public final class AuthorizationGuard {

    private AuthorizationGuard() {
    }

    public static User requireAuthenticated(SessionContext session) {
        User user = session.getCurrentUser()
                .orElseThrow(() -> new AuthenticationException("Please log in to perform this action."));
        if (user.getAccountStatus() == AccountStatus.DEACTIVATED) {
            session.clear();
            throw new AuthorizationException("Your account has been deactivated. Please contact an administrator.");
        }
        return user;
    }

    public static User requireRole(SessionContext session, RoleType... allowedRoles) {
        User user = requireAuthenticated(session);
        boolean matched = Arrays.stream(allowedRoles).anyMatch(r -> r == user.getRoleType());
        if (!matched) {
            throw new AuthorizationException(
                    "Access denied for role " + user.getRoleType().getDisplayName() + ".");
        }
        return user;
    }

    public static void requireSelfOrRoles(User actor, long ownerUserId, RoleType... privilegedRoles) {
        if (actor.getUserId() == ownerUserId) {
            return;
        }
        boolean matched = Arrays.stream(privilegedRoles).anyMatch(r -> r == actor.getRoleType());
        if (!matched) {
            throw new AuthorizationException("You are not authorized to access another user's record.");
        }
    }
}
