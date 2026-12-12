package com.emergency.service.auth;

import com.emergency.config.TransactionManager;
import com.emergency.dao.auth.RoleDao;
import com.emergency.dao.auth.UserDao;
import com.emergency.dao.auth.UserPreferenceDao;
import com.emergency.dao.auth.UserPreferenceDao.UserPreference;
import com.emergency.dao.auth.UserProfileDao;
import com.emergency.dao.dispatch.AmbulanceAssignmentDao;
import com.emergency.dao.dispatch.AmbulancePersonnelDao;
import com.emergency.exception.BusinessRuleException;
import com.emergency.exception.NotFoundException;
import com.emergency.model.entity.AmbulancePersonnel;
import com.emergency.model.entity.Role;
import com.emergency.model.entity.User;
import com.emergency.model.entity.UserProfile;
import com.emergency.model.enums.AccountStatus;
import com.emergency.model.enums.EmploymentStatus;
import com.emergency.model.enums.OperationalZone;
import com.emergency.model.enums.QualificationLevel;
import com.emergency.model.enums.RoleType;
import com.emergency.security.AuthorizationGuard;
import com.emergency.security.PasswordHasher;
import com.emergency.security.SessionContext;
import com.emergency.service.governance.AuditService;
import com.emergency.validation.InputValidator;
import java.util.List;
import java.util.Optional;

/**
 * Manages staff account provisioning, profile updates, and non-destructive account deactivation.
 */
public class UserService {

    private final TransactionManager txManager;
    private final UserDao userDao;
    private final RoleDao roleDao;
    private final UserProfileDao userProfileDao;
    private final UserPreferenceDao userPreferenceDao;
    private final AmbulancePersonnelDao personnelDao;
    private final AmbulanceAssignmentDao assignmentDao;
    private final AuditService auditService;
    private final SessionContext sessionContext;

    public UserService(
            TransactionManager txManager,
            UserDao userDao,
            RoleDao roleDao,
            UserProfileDao userProfileDao,
            AmbulancePersonnelDao personnelDao,
            AmbulanceAssignmentDao assignmentDao,
            AuditService auditService,
            SessionContext sessionContext) {
        this(txManager, userDao, roleDao, userProfileDao, new UserPreferenceDao(),
                personnelDao, assignmentDao, auditService, sessionContext);
    }

    public UserService(
            TransactionManager txManager,
            UserDao userDao,
            RoleDao roleDao,
            UserProfileDao userProfileDao,
            UserPreferenceDao userPreferenceDao,
            AmbulancePersonnelDao personnelDao,
            AmbulanceAssignmentDao assignmentDao,
            AuditService auditService,
            SessionContext sessionContext) {
        this.txManager = txManager;
        this.userDao = userDao;
        this.roleDao = roleDao;
        this.userProfileDao = userProfileDao;
        this.userPreferenceDao = userPreferenceDao;
        this.personnelDao = personnelDao;
        this.assignmentDao = assignmentDao;
        this.auditService = auditService;
        this.sessionContext = sessionContext;
    }

    public User createStaffUser(
            String fullName,
            String phone,
            String email,
            String rawPassword,
            RoleType staffRole,
            String employeeCode,
            QualificationLevel qualificationLevel) {
        User admin = AuthorizationGuard.requireRole(sessionContext, RoleType.ADMIN);
        InputValidator.requireNonNull(staffRole, "Staff role");
        if (staffRole == RoleType.PUBLIC_USER) {
            throw new BusinessRuleException("Use public registration for PUBLIC_USER accounts.");
        }

        String cleanName = InputValidator.requireNonBlank(fullName, "Full name", 120);
        String cleanPhone = InputValidator.requirePhone(phone, "Phone number");
        String cleanEmail = InputValidator.requireEmail(email, "Email");
        String validPassword = InputValidator.requirePassword(rawPassword);

        String cleanEmpCode = null;
        if (staffRole == RoleType.AMBULANCE_PERSONNEL) {
            cleanEmpCode = InputValidator.requireNonBlank(employeeCode, "Employee code", 30);
            InputValidator.requireNonNull(qualificationLevel, "Qualification level");
        }
        final String finalEmpCode = cleanEmpCode;
        String passwordHash = PasswordHasher.hash(validPassword);

        return txManager.inTransaction(conn -> {
            if (userDao.existsByPhoneOrEmail(conn, cleanPhone, cleanEmail)) {
                throw new BusinessRuleException("A user with this phone number or email already exists.");
            }
            Role role = roleDao.findByRoleType(conn, staffRole)
                    .orElseThrow(() -> new NotFoundException("Role not found: " + staffRole));

            User staff = new User();
            staff.setFullName(cleanName);
            staff.setPhone(cleanPhone);
            staff.setEmail(cleanEmail);
            staff.setPasswordHash(passwordHash);
            staff.setRoleId(role.getRoleId());
            staff.setRoleType(staffRole);
            staff.setAccountStatus(AccountStatus.ACTIVE);
            long staffId = userDao.insert(conn, staff);

            if (staffRole == RoleType.AMBULANCE_PERSONNEL) {
                AmbulancePersonnel p = new AmbulancePersonnel();
                p.setUserId(staffId);
                p.setEmployeeCode(finalEmpCode);
                p.setContactNumber(cleanPhone);
                p.setQualificationLevel(qualificationLevel);
                p.setEmploymentStatus(EmploymentStatus.ACTIVE);
                personnelDao.insert(conn, p);
            }

            auditService.record(conn, admin.getUserId(), "CREATE_STAFF_USER", "USER", staffId,
                    null, staffRole.name(), "Provisioned staff account for " + cleanName);
            return staff;
        });
    }

    public List<User> listAllUsers() {
        AuthorizationGuard.requireRole(sessionContext, RoleType.ADMIN);
        return txManager.inReadOnly(userDao::findAll);
    }

    public void setAccountStatus(long targetUserId, AccountStatus newStatus, String reason) {
        User admin = AuthorizationGuard.requireRole(sessionContext, RoleType.ADMIN);
        InputValidator.requireNonNull(newStatus, "Account status");
        String cleanReason = InputValidator.requireNonBlank(reason, "Status change reason", 500);

        if (admin.getUserId() == targetUserId && newStatus != AccountStatus.ACTIVE) {
            throw new BusinessRuleException("Administrators cannot deactivate or suspend their own active account.");
        }

        txManager.inTransactionVoid(conn -> {
            User target = userDao.findById(conn, targetUserId)
                    .orElseThrow(() -> new NotFoundException("User account not found."));

            if (target.getRoleType() == RoleType.AMBULANCE_PERSONNEL && newStatus == AccountStatus.DEACTIVATED) {
                Optional<AmbulancePersonnel> personnel = personnelDao.findByUserId(conn, targetUserId);
                if (personnel.isPresent()) {
                    if (assignmentDao.findActiveByPersonnelId(conn, personnel.get().getPersonnelId()).isPresent()) {
                        throw new BusinessRuleException(
                                "Cannot deactivate ambulance personnel while assigned to an active dispatch.");
                    }
                    personnelDao.updateStatus(conn, personnel.get().getPersonnelId(), EmploymentStatus.INACTIVE);
                }
            } else if (target.getRoleType() == RoleType.AMBULANCE_PERSONNEL && newStatus == AccountStatus.ACTIVE) {
                Optional<AmbulancePersonnel> personnel = personnelDao.findByUserId(conn, targetUserId);
                if (personnel.isPresent()) {
                    personnelDao.updateStatus(conn, personnel.get().getPersonnelId(), EmploymentStatus.ACTIVE);
                }
            }

            AccountStatus previous = target.getAccountStatus();
            userDao.updateAccountStatus(conn, targetUserId, newStatus);
            auditService.record(conn, admin.getUserId(), "USER_STATUS_CHANGE", "USER", targetUserId,
                    previous.name(), newStatus.name(), cleanReason);
        });
    }

    public Optional<UserProfile> getOwnProfile() {
        User actor = AuthorizationGuard.requireAuthenticated(sessionContext);
        return txManager.inReadOnly(conn -> userProfileDao.findByUserId(conn, actor.getUserId()));
    }

    public User updateOwnProfile(
            String fullName,
            String phone,
            String email,
            OperationalZone defaultZone,
            String addressLine,
            String landmarkNote,
            String emergencyContactName,
            String emergencyContactPhone) {
        User actor = AuthorizationGuard.requireAuthenticated(sessionContext);
        String cleanName = InputValidator.requireNonBlank(fullName, "Full name", 120);
        String cleanPhone = InputValidator.requirePhone(phone, "Phone number");
        String cleanEmail = InputValidator.optionalEmail(email, "Email");
        String cleanAddress = InputValidator.optionalTrimmed(addressLine, "Address", 255);
        String cleanLandmark = InputValidator.optionalTrimmed(landmarkNote, "Landmark", 255);
        String cleanIceName = InputValidator.optionalTrimmed(emergencyContactName, "Emergency contact name", 120);
        String cleanIcePhone = InputValidator.optionalPhone(emergencyContactPhone, "Emergency contact phone");

        User updated = txManager.inTransaction(conn -> {
            User current = userDao.findById(conn, actor.getUserId())
                    .orElseThrow(() -> new NotFoundException("User account not found."));

            userDao.updateBasicDetails(conn, actor.getUserId(), cleanName, cleanPhone, cleanEmail);

            UserProfile profile = new UserProfile();
            profile.setUserId(actor.getUserId());
            profile.setDefaultZone(defaultZone);
            profile.setAddressLine(cleanAddress);
            profile.setLandmarkNote(cleanLandmark);
            profile.setEmergencyContactName(cleanIceName);
            profile.setEmergencyContactPhone(cleanIcePhone);
            userProfileDao.upsert(conn, profile);

            auditService.record(conn, actor.getUserId(), "UPDATE_PROFILE", "USER", actor.getUserId(),
                    current.getFullName(), cleanName, "Updated user profile");
            return userDao.findById(conn, actor.getUserId()).orElseThrow();
        });
        sessionContext.startSession(updated);
        return updated;
    }

    public Optional<UserPreference> findOwnPreferences() {
        User actor = AuthorizationGuard.requireAuthenticated(sessionContext);
        return txManager.inReadOnly(conn -> userPreferenceDao.findByUserId(conn, actor.getUserId()));
    }

    public UserPreference getOwnPreferences() {
        return findOwnPreferences().orElse(new UserPreference("SOFT_TEAL", false));
    }

    public UserPreference saveOwnPreferences(String themeName, boolean sidebarCollapsed) {
        User actor = AuthorizationGuard.requireAuthenticated(sessionContext);
        String normalizedTheme = switch (themeName == null ? "SOFT_TEAL" : themeName.trim().toUpperCase()) {
            case "DEEP_OCEAN", "SAGE_MIST" -> themeName.trim().toUpperCase();
            default -> "SOFT_TEAL";
        };
        txManager.inTransactionVoid(conn ->
                userPreferenceDao.upsert(conn, actor.getUserId(), normalizedTheme, sidebarCollapsed));
        return new UserPreference(normalizedTheme, sidebarCollapsed);
    }
}
