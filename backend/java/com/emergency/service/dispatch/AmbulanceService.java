package com.emergency.service.dispatch;

import com.emergency.config.TransactionManager;
import com.emergency.dao.dispatch.AmbulanceAssignmentDao;
import com.emergency.dao.dispatch.AmbulanceDao;
import com.emergency.dao.dispatch.AmbulancePersonnelDao;
import com.emergency.exception.BusinessRuleException;
import com.emergency.exception.NotFoundException;
import com.emergency.model.entity.Ambulance;
import com.emergency.model.entity.AmbulancePersonnel;
import com.emergency.model.entity.User;
import com.emergency.model.enums.AmbulanceStatus;
import com.emergency.model.enums.AmbulanceType;
import com.emergency.model.enums.EmploymentStatus;
import com.emergency.model.enums.OperationalZone;
import com.emergency.model.enums.RoleType;
import com.emergency.security.AuthorizationGuard;
import com.emergency.security.SessionContext;
import com.emergency.service.governance.AuditService;
import com.emergency.validation.InputValidator;
import java.util.List;

/**
 * Fleet and crew roster management preserving historical assignment integrity.
 */
public class AmbulanceService {

    private final TransactionManager txManager;
    private final AmbulanceDao ambulanceDao;
    private final AmbulancePersonnelDao personnelDao;
    private final AmbulanceAssignmentDao assignmentDao;
    private final AuditService auditService;
    private final SessionContext sessionContext;

    public AmbulanceService(
            TransactionManager txManager,
            AmbulanceDao ambulanceDao,
            AmbulancePersonnelDao personnelDao,
            AmbulanceAssignmentDao assignmentDao,
            AuditService auditService,
            SessionContext sessionContext) {
        this.txManager = txManager;
        this.ambulanceDao = ambulanceDao;
        this.personnelDao = personnelDao;
        this.assignmentDao = assignmentDao;
        this.auditService = auditService;
        this.sessionContext = sessionContext;
    }

    public List<Ambulance> listAllAmbulances(boolean activeOnly) {
        AuthorizationGuard.requireRole(sessionContext,
                RoleType.ADMIN, RoleType.DISPATCHER, RoleType.CALL_OPERATOR, RoleType.AMBULANCE_PERSONNEL);
        return txManager.inReadOnly(conn -> ambulanceDao.findAll(conn, activeOnly));
    }

    public List<Ambulance> listAvailableAmbulances() {
        AuthorizationGuard.requireRole(sessionContext, RoleType.DISPATCHER, RoleType.ADMIN);
        return txManager.inReadOnly(ambulanceDao::findAvailable);
    }

    public List<AmbulancePersonnel> listPersonnel(boolean activeOnly) {
        AuthorizationGuard.requireRole(sessionContext, RoleType.ADMIN, RoleType.DISPATCHER);
        return txManager.inReadOnly(conn -> personnelDao.findAll(conn, activeOnly));
    }

    public Ambulance createAmbulance(
            String registrationNumber,
            AmbulanceType type,
            OperationalZone zone,
            Long assignedPersonnelId,
            String notes) {
        User admin = AuthorizationGuard.requireRole(sessionContext, RoleType.ADMIN);
        String cleanReg = InputValidator.requireNonBlank(registrationNumber, "Registration number", 30).toUpperCase();
        InputValidator.requireNonNull(type, "Ambulance type");
        InputValidator.requireNonNull(zone, "Operational zone");
        String cleanNotes = InputValidator.optionalTrimmed(notes, "Notes", 500);

        return txManager.inTransaction(conn -> {
            if (assignedPersonnelId != null) {
                AmbulancePersonnel crew = personnelDao.findById(conn, assignedPersonnelId)
                        .orElseThrow(() -> new NotFoundException("Assigned personnel not found."));
                if (crew.getEmploymentStatus() != EmploymentStatus.ACTIVE) {
                    throw new BusinessRuleException("Assigned personnel is not active.");
                }
            }
            Ambulance amb = new Ambulance();
            amb.setRegistrationNumber(cleanReg);
            amb.setAmbulanceType(type);
            amb.setOperationalZone(zone);
            amb.setOperationalStatus(AmbulanceStatus.AVAILABLE);
            amb.setAssignedPersonnelId(assignedPersonnelId);
            amb.setNotes(cleanNotes);
            amb.setActiveStatus(true);
            long id = ambulanceDao.insert(conn, amb);

            auditService.record(conn, admin.getUserId(), "CREATE_AMBULANCE", "AMBULANCE", id,
                    null, cleanReg, "Registered " + type.name() + " in " + zone.name());
            return ambulanceDao.findById(conn, id).orElse(amb);
        });
    }

    public Ambulance updateAmbulance(
            long ambulanceId,
            String registrationNumber,
            AmbulanceType type,
            OperationalZone zone,
            AmbulanceStatus status,
            Long assignedPersonnelId,
            String notes,
            boolean activeStatus) {
        User admin = AuthorizationGuard.requireRole(sessionContext, RoleType.ADMIN);
        String cleanReg = InputValidator.requireNonBlank(registrationNumber, "Registration number", 30).toUpperCase();
        InputValidator.requireNonNull(type, "Ambulance type");
        InputValidator.requireNonNull(zone, "Operational zone");
        InputValidator.requireNonNull(status, "Operational status");
        String cleanNotes = InputValidator.optionalTrimmed(notes, "Notes", 500);

        return txManager.inTransaction(conn -> {
            Ambulance existing = ambulanceDao.findByIdForUpdate(conn, ambulanceId)
                    .orElseThrow(() -> new NotFoundException("Ambulance not found."));

            boolean hasActiveAssignment = assignmentDao.findActiveByAmbulanceId(conn, ambulanceId).isPresent();
            if (hasActiveAssignment) {
                if (!activeStatus) {
                    throw new BusinessRuleException("Cannot deactivate an ambulance with an active assignment.");
                }
                if (status != existing.getOperationalStatus()) {
                    throw new BusinessRuleException(
                            "Cannot manually override operational status while ambulance has an active assignment.");
                }
            }

            if (assignedPersonnelId != null) {
                AmbulancePersonnel crew = personnelDao.findById(conn, assignedPersonnelId)
                        .orElseThrow(() -> new NotFoundException("Assigned personnel not found."));
                if (crew.getEmploymentStatus() != EmploymentStatus.ACTIVE) {
                    throw new BusinessRuleException("Assigned personnel is not active.");
                }
            }

            String prev = existing.getRegistrationNumber() + "/" + existing.getOperationalStatus() + "/active=" + existing.isActiveStatus();
            existing.setRegistrationNumber(cleanReg);
            existing.setAmbulanceType(type);
            existing.setOperationalZone(zone);
            existing.setOperationalStatus(status);
            existing.setAssignedPersonnelId(assignedPersonnelId);
            existing.setNotes(cleanNotes);
            existing.setActiveStatus(activeStatus);
            ambulanceDao.updateDetails(conn, existing);

            auditService.record(conn, admin.getUserId(), "UPDATE_AMBULANCE", "AMBULANCE", ambulanceId,
                    prev, cleanReg + "/" + status + "/active=" + activeStatus, "Updated ambulance configuration");
            return ambulanceDao.findById(conn, ambulanceId).orElse(existing);
        });
    }

    public void toggleMaintenanceStatus(long ambulanceId, boolean outOfService, String reason) {
        User actor = AuthorizationGuard.requireRole(sessionContext, RoleType.ADMIN, RoleType.DISPATCHER);
        String cleanReason = InputValidator.requireNonBlank(reason, "Status reason", 500);

        txManager.inTransactionVoid(conn -> {
            Ambulance amb = ambulanceDao.findByIdForUpdate(conn, ambulanceId)
                    .orElseThrow(() -> new NotFoundException("Ambulance not found."));
            if (assignmentDao.findActiveByAmbulanceId(conn, ambulanceId).isPresent()) {
                throw new BusinessRuleException("Cannot change availability while ambulance is on an active dispatch.");
            }
            AmbulanceStatus target = outOfService ? AmbulanceStatus.OUT_OF_SERVICE : AmbulanceStatus.AVAILABLE;
            AmbulanceStatus prev = amb.getOperationalStatus();
            ambulanceDao.updateOperationalStatus(conn, ambulanceId, target);

            auditService.record(conn, actor.getUserId(), "AMBULANCE_MAINTENANCE_TOGGLE", "AMBULANCE", ambulanceId,
                    prev.name(), target.name(), cleanReason);
        });
    }
}
