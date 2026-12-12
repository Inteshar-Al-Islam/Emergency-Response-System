package com.emergency.service.auth;

import com.emergency.config.TransactionManager;
import com.emergency.dao.auth.RoleDao;
import com.emergency.dao.auth.UserDao;
import com.emergency.dao.auth.UserProfileDao;
import com.emergency.dao.governance.AccountRiskDao;
import com.emergency.exception.AuthenticationException;
import com.emergency.exception.BusinessRuleException;
import com.emergency.exception.NotFoundException;
import com.emergency.model.entity.AccountRisk;
import com.emergency.model.entity.Role;
import com.emergency.model.entity.User;
import com.emergency.model.entity.UserProfile;
import com.emergency.model.enums.AccountStatus;
import com.emergency.model.enums.OperationalZone;
import com.emergency.model.enums.ReviewStatus;
import com.emergency.model.enums.RiskLevel;
import com.emergency.model.enums.RoleType;
import com.emergency.security.PasswordHasher;
import com.emergency.security.SessionContext;
import com.emergency.service.governance.AuditService;
import com.emergency.validation.InputValidator;
import java.util.Optional;

/**
 * Handles public self-registration, BCrypt authentication, and desktop session lifecycle.
 */
public class AuthenticationService {

    private final TransactionManager txManager;
    private final UserDao userDao;
    private final RoleDao roleDao;
    private final UserProfileDao userProfileDao;
    private final AccountRiskDao accountRiskDao;
    private final AuditService auditService;
    private final SessionContext sessionContext;

    public AuthenticationService(
            TransactionManager txManager,
            UserDao userDao,
            RoleDao roleDao,
            UserProfileDao userProfileDao,
            AccountRiskDao accountRiskDao,
            AuditService auditService,
            SessionContext sessionContext) {
        this.txManager = txManager;
        this.userDao = userDao;
        this.roleDao = roleDao;
        this.userProfileDao = userProfileDao;
        this.accountRiskDao = accountRiskDao;
        this.auditService = auditService;
        this.sessionContext = sessionContext;
    }

    public User registerPublicUser(
            String fullName,
            String phone,
            String email,
            String rawPassword,
            OperationalZone defaultZone,
            String addressLine,
            String landmarkNote,
            String emergencyContactName,
            String emergencyContactPhone) {
        String cleanName = InputValidator.requireNonBlank(fullName, "Full name", 120);
        String cleanPhone = InputValidator.requirePhone(phone, "Phone number");
        String cleanEmail = InputValidator.requireEmail(email, "Email");
        String validPassword = InputValidator.requirePassword(rawPassword);
        String cleanAddress = InputValidator.optionalTrimmed(addressLine, "Address", 255);
        String cleanLandmark = InputValidator.optionalTrimmed(landmarkNote, "Landmark", 255);
        String cleanIceName = InputValidator.optionalTrimmed(emergencyContactName, "Emergency contact name", 120);
        String cleanIcePhone = InputValidator.optionalPhone(emergencyContactPhone, "Emergency contact phone");

        String passwordHash = PasswordHasher.hash(validPassword);

        return txManager.inTransaction(conn -> {
            if (userDao.existsByPhoneOrEmail(conn, cleanPhone, cleanEmail)) {
                throw new BusinessRuleException("An account with this phone number or email already exists.");
            }
            Role publicRole = roleDao.findByRoleType(conn, RoleType.PUBLIC_USER)
                    .orElseThrow(() -> new NotFoundException("PUBLIC_USER role configuration is missing."));

            User user = new User();
            user.setFullName(cleanName);
            user.setPhone(cleanPhone);
            user.setEmail(cleanEmail);
            user.setPasswordHash(passwordHash);
            user.setRoleId(publicRole.getRoleId());
            user.setRoleType(RoleType.PUBLIC_USER);
            user.setAccountStatus(AccountStatus.ACTIVE);
            long userId = userDao.insert(conn, user);

            UserProfile profile = new UserProfile();
            profile.setUserId(userId);
            profile.setDefaultZone(defaultZone);
            profile.setAddressLine(cleanAddress);
            profile.setLandmarkNote(cleanLandmark);
            profile.setEmergencyContactName(cleanIceName);
            profile.setEmergencyContactPhone(cleanIcePhone);
            userProfileDao.upsert(conn, profile);

            AccountRisk risk = new AccountRisk();
            risk.setUserId(userId);
            risk.setRiskLevel(RiskLevel.GREEN);
            risk.setConfirmedMisuseCount(0);
            risk.setReviewStatus(ReviewStatus.NONE);
            accountRiskDao.upsert(conn, risk);

            auditService.record(conn, userId, "PUBLIC_REGISTER", "USER", userId,
                    null, "ACTIVE", "Public user registered");
            return user;
        });
    }

    public User login(String identifier, String rawPassword) {
        String cleanIdentifier = InputValidator.requireNonBlank(identifier, "Email or phone", 160);
        if (rawPassword == null || rawPassword.isEmpty()) {
            throw new AuthenticationException("Invalid credentials.");
        }

        User authenticated = txManager.inTransaction(conn -> {
            User user = userDao.findByLoginIdentifier(conn, cleanIdentifier)
                    .orElseThrow(() -> new AuthenticationException("Invalid credentials."));

            if (!PasswordHasher.verify(rawPassword, user.getPasswordHash())) {
                throw new AuthenticationException("Invalid credentials.");
            }
            if (user.getAccountStatus() == AccountStatus.DEACTIVATED) {
                throw new AuthenticationException("This account is deactivated. Contact an administrator.");
            }
            auditService.record(conn, user.getUserId(), "LOGIN_SUCCESS", "USER", user.getUserId(),
                    null, user.getRoleType().name(), "Authenticated desktop session started");
            return user;
        });

        sessionContext.startSession(authenticated);
        return authenticated;
    }

    public void logout() {
        Optional<User> current = sessionContext.getCurrentUser();
        try {
            if (current.isPresent()) {
                User actor = current.get();
                txManager.inTransactionVoid(conn -> auditService.record(
                        conn, actor.getUserId(), "LOGOUT", "USER", actor.getUserId(),
                        null, null, "Session closed"));
            }
        } finally {
            sessionContext.clear();
        }
    }

    public Optional<User> getCurrentUser() {
        return sessionContext.getCurrentUser();
    }
}
