package com.emergency.service.dispatch;

import com.emergency.config.TransactionManager;
import com.emergency.dao.dispatch.AmbulanceAssignmentDao;
import com.emergency.dao.dispatch.AmbulanceDao;
import com.emergency.dao.dispatch.AmbulancePersonnelDao;
import com.emergency.dao.dispatch.AssignmentStatusHistoryDao;
import com.emergency.dao.intake.CaseStatusHistoryDao;
import com.emergency.dao.intake.EmergencyCaseDao;
import com.emergency.exception.AuthorizationException;
import com.emergency.exception.BusinessRuleException;
import com.emergency.exception.NotFoundException;
import com.emergency.model.entity.Ambulance;
import com.emergency.model.entity.AmbulanceAssignment;
import com.emergency.model.entity.AmbulancePersonnel;
import com.emergency.model.entity.AssignmentStatusHistory;
import com.emergency.model.entity.CaseStatusHistory;
import com.emergency.model.entity.EmergencyCase;
import com.emergency.model.entity.User;
import com.emergency.model.enums.AmbulanceStatus;
import com.emergency.model.enums.AssignmentStatus;
import com.emergency.model.enums.CaseStatus;
import com.emergency.model.enums.RoleType;
import com.emergency.security.AuthorizationGuard;
import com.emergency.security.SessionContext;
import com.emergency.service.governance.AuditService;
import com.emergency.validation.InputValidator;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Operational tracking service for Ambulance Personnel (acknowledge, field status updates,
 * transport completion, and inability-to-respond handling).
 */
public class AmbulanceOperationService {

    private final TransactionManager txManager;
    private final AmbulancePersonnelDao personnelDao;
    private final AmbulanceAssignmentDao assignmentDao;
    private final AmbulanceDao ambulanceDao;
    private final EmergencyCaseDao caseDao;
    private final CaseStatusHistoryDao caseHistoryDao;
    private final AssignmentStatusHistoryDao assignmentHistoryDao;
    private final AuditService auditService;
    private final SessionContext sessionContext;

    public AmbulanceOperationService(
            TransactionManager txManager,
            AmbulancePersonnelDao personnelDao,
            AmbulanceAssignmentDao assignmentDao,
            AmbulanceDao ambulanceDao,
            EmergencyCaseDao caseDao,
            CaseStatusHistoryDao caseHistoryDao,
            AssignmentStatusHistoryDao assignmentHistoryDao,
            AuditService auditService,
            SessionContext sessionContext) {
        this.txManager = txManager;
        this.personnelDao = personnelDao;
        this.assignmentDao = assignmentDao;
        this.ambulanceDao = ambulanceDao;
        this.caseDao = caseDao;
        this.caseHistoryDao = caseHistoryDao;
        this.assignmentHistoryDao = assignmentHistoryDao;
        this.auditService = auditService;
        this.sessionContext = sessionContext;
    }

    public Optional<AmbulanceAssignment> getMyActiveAssignment() {
        User actor = AuthorizationGuard.requireRole(sessionContext, RoleType.AMBULANCE_PERSONNEL);
        return txManager.inReadOnly(conn -> {
            AmbulancePersonnel p = personnelDao.findByUserId(conn, actor.getUserId())
                    .orElseThrow(() -> new NotFoundException("Ambulance personnel profile not found."));
            return assignmentDao.findActiveByPersonnelId(conn, p.getPersonnelId());
        });
    }

    public AmbulancePersonnel getMyPersonnelProfile() {
        User actor = AuthorizationGuard.requireRole(sessionContext, RoleType.AMBULANCE_PERSONNEL);
        return txManager.inReadOnly(conn -> personnelDao.findByUserId(conn, actor.getUserId())
                .orElseThrow(() -> new NotFoundException("Ambulance personnel profile not found.")));
    }

    public List<Ambulance> getMyAssignedVehicles() {
        User actor = AuthorizationGuard.requireRole(sessionContext, RoleType.AMBULANCE_PERSONNEL);
        return txManager.inReadOnly(conn -> {
            AmbulancePersonnel p = personnelDao.findByUserId(conn, actor.getUserId())
                    .orElseThrow(() -> new NotFoundException("Ambulance personnel profile not found."));
            return ambulanceDao.findByAssignedPersonnel(conn, p.getPersonnelId());
        });
    }

    public List<AmbulanceAssignment> getMyOperationalHistory() {
        User actor = AuthorizationGuard.requireRole(sessionContext, RoleType.AMBULANCE_PERSONNEL);
        return txManager.inReadOnly(conn -> {
            AmbulancePersonnel p = personnelDao.findByUserId(conn, actor.getUserId())
                    .orElseThrow(() -> new NotFoundException("Ambulance personnel profile not found."));
            return assignmentDao.findByPersonnelHistory(conn, p.getPersonnelId());
        });
    }

    public void acknowledgeAssignment(long assignmentId) {
        User actor = AuthorizationGuard.requireRole(sessionContext, RoleType.AMBULANCE_PERSONNEL);

        txManager.inTransactionVoid(conn -> {
            AmbulancePersonnel personnel = personnelDao.findByUserId(conn, actor.getUserId())
                    .orElseThrow(() -> new NotFoundException("Ambulance personnel profile not found."));
            AmbulanceAssignment aa = assignmentDao.findById(conn, assignmentId)
                    .orElseThrow(() -> new NotFoundException("Assignment not found."));

            Ambulance amb = ambulanceDao.findByIdForUpdate(conn, aa.getAmbulanceId())
                    .orElseThrow(() -> new NotFoundException("Ambulance not found."));
            verifyPersonnelOwnership(aa, amb, personnel);

            if (aa.getAssignmentStatus() != AssignmentStatus.ASSIGNED) {
                throw new BusinessRuleException(
                        "Assignment can only be acknowledged from ASSIGNED state (current: "
                        + aa.getAssignmentStatus().getDisplayName() + ").");
            }

            assignmentDao.updateProgress(conn, assignmentId, AssignmentStatus.ACKNOWLEDGED,
                    Instant.now(), null, null);

            AssignmentStatusHistory ash = new AssignmentStatusHistory();
            ash.setAssignmentId(assignmentId);
            ash.setFromStatus(AssignmentStatus.ASSIGNED.name());
            ash.setToStatus(AssignmentStatus.ACKNOWLEDGED.name());
            ash.setChangedByUserId(actor.getUserId());
            ash.setNotes("Acknowledged by crew " + personnel.getEmployeeCode());
            assignmentHistoryDao.insert(conn, ash);

            auditService.record(conn, actor.getUserId(), "ACKNOWLEDGE_ASSIGNMENT", "AMBULANCE_ASSIGNMENT",
                    assignmentId, AssignmentStatus.ASSIGNED.name(), AssignmentStatus.ACKNOWLEDGED.name(),
                    "Crew acknowledged dispatch");
        });
    }

    public void advanceFieldStatus(long assignmentId, CaseStatus targetCaseStatus, String notes) {
        User actor = AuthorizationGuard.requireRole(sessionContext, RoleType.AMBULANCE_PERSONNEL);
        InputValidator.requireNonNull(targetCaseStatus, "Target status");
        String cleanNote = InputValidator.optionalTrimmed(notes, "Operational note", 500);

        txManager.inTransactionVoid(conn -> {
            AmbulancePersonnel personnel = personnelDao.findByUserId(conn, actor.getUserId())
                    .orElseThrow(() -> new NotFoundException("Ambulance personnel profile not found."));
            AmbulanceAssignment aa = assignmentDao.findById(conn, assignmentId)
                    .orElseThrow(() -> new NotFoundException("Assignment not found."));

            Ambulance amb = ambulanceDao.findByIdForUpdate(conn, aa.getAmbulanceId())
                    .orElseThrow(() -> new NotFoundException("Ambulance not found."));
            verifyPersonnelOwnership(aa, amb, personnel);

            if (!aa.getAssignmentStatus().isActive() || aa.getReleasedAt() != null) {
                throw new BusinessRuleException("This assignment is no longer active.");
            }

            EmergencyCase ec = caseDao.findByIdForUpdate(conn, aa.getCaseId())
                    .orElseThrow(() -> new NotFoundException("Emergency case not found."));

            CaseStatus currentCaseStatus = ec.getCaseStatus();
            if (!isAllowedCrewStep(currentCaseStatus, targetCaseStatus)) {
                throw new BusinessRuleException(
                        "Invalid operational transition: " + currentCaseStatus.getDisplayName()
                        + " -> " + targetCaseStatus.getDisplayName());
            }

            AssignmentStatus nextAssignmentStatus = mapCaseToAssignmentStatus(targetCaseStatus);
            AmbulanceStatus nextAmbulanceStatus = mapCaseToAmbulanceStatus(targetCaseStatus);
            Instant releasedAt = (targetCaseStatus == CaseStatus.COMPLETED) ? Instant.now() : null;
            Instant ackAt = (aa.getAcknowledgedAt() == null && targetCaseStatus == CaseStatus.EN_ROUTE)
                    ? Instant.now() : null;

            assignmentDao.updateProgress(conn, assignmentId, nextAssignmentStatus, ackAt, releasedAt, cleanNote);
            ambulanceDao.updateOperationalStatus(conn, amb.getAmbulanceId(), nextAmbulanceStatus);
            caseDao.updateStatus(conn, ec.getCaseId(), targetCaseStatus, null);

            String noteText = cleanNote != null ? cleanNote : "Updated to " + targetCaseStatus.getDisplayName();

            CaseStatusHistory csh = new CaseStatusHistory();
            csh.setCaseId(ec.getCaseId());
            csh.setFromStatus(currentCaseStatus.name());
            csh.setToStatus(targetCaseStatus.name());
            csh.setFromSeverity(ec.getSeverityLevel());
            csh.setToSeverity(ec.getSeverityLevel());
            csh.setChangedByUserId(actor.getUserId());
            csh.setChangeNote(noteText);
            caseHistoryDao.insert(conn, csh);

            AssignmentStatusHistory ash = new AssignmentStatusHistory();
            ash.setAssignmentId(assignmentId);
            ash.setFromStatus(aa.getAssignmentStatus().name());
            ash.setToStatus(nextAssignmentStatus.name());
            ash.setChangedByUserId(actor.getUserId());
            ash.setNotes(noteText);
            assignmentHistoryDao.insert(conn, ash);

            auditService.record(conn, actor.getUserId(), "CREW_STATUS_UPDATE", "EMERGENCY_CASE", ec.getCaseId(),
                    currentCaseStatus.name(), targetCaseStatus.name(), noteText);
        });
    }

    public void reportInabilityToRespond(long assignmentId, String reason, boolean markVehicleOutOfService) {
        User actor = AuthorizationGuard.requireRole(sessionContext, RoleType.AMBULANCE_PERSONNEL);
        String cleanReason = InputValidator.requireNonBlank(reason, "Inability reason", 500);

        txManager.inTransactionVoid(conn -> {
            AmbulancePersonnel personnel = personnelDao.findByUserId(conn, actor.getUserId())
                    .orElseThrow(() -> new NotFoundException("Ambulance personnel profile not found."));
            AmbulanceAssignment aa = assignmentDao.findById(conn, assignmentId)
                    .orElseThrow(() -> new NotFoundException("Assignment not found."));

            Ambulance amb = ambulanceDao.findByIdForUpdate(conn, aa.getAmbulanceId())
                    .orElseThrow(() -> new NotFoundException("Ambulance not found."));
            verifyPersonnelOwnership(aa, amb, personnel);

            if (!aa.getAssignmentStatus().canPersonnelReportInability() || aa.getReleasedAt() != null) {
                throw new BusinessRuleException(
                        "Inability to respond can only be reported before arrival at scene (current: "
                        + aa.getAssignmentStatus().getDisplayName() + ").");
            }

            EmergencyCase ec = caseDao.findByIdForUpdate(conn, aa.getCaseId())
                    .orElseThrow(() -> new NotFoundException("Emergency case not found."));

            AmbulanceStatus targetAmbStatus = markVehicleOutOfService
                    ? AmbulanceStatus.OUT_OF_SERVICE
                    : AmbulanceStatus.AVAILABLE;

            assignmentDao.updateProgress(conn, assignmentId, AssignmentStatus.ABORTED, null, Instant.now(), cleanReason);
            ambulanceDao.updateOperationalStatus(conn, amb.getAmbulanceId(), targetAmbStatus);

            CaseStatus prevCaseStatus = ec.getCaseStatus();
            caseDao.updateStatus(conn, ec.getCaseId(), CaseStatus.UNDER_REVIEW, null);

            String note = "Crew unable to respond (" + amb.getRegistrationNumber() + "): " + cleanReason;

            CaseStatusHistory csh = new CaseStatusHistory();
            csh.setCaseId(ec.getCaseId());
            csh.setFromStatus(prevCaseStatus.name());
            csh.setToStatus(CaseStatus.UNDER_REVIEW.name());
            csh.setFromSeverity(ec.getSeverityLevel());
            csh.setToSeverity(ec.getSeverityLevel());
            csh.setChangedByUserId(actor.getUserId());
            csh.setChangeNote(note);
            caseHistoryDao.insert(conn, csh);

            AssignmentStatusHistory ash = new AssignmentStatusHistory();
            ash.setAssignmentId(assignmentId);
            ash.setFromStatus(aa.getAssignmentStatus().name());
            ash.setToStatus(AssignmentStatus.ABORTED.name());
            ash.setChangedByUserId(actor.getUserId());
            ash.setNotes(note);
            assignmentHistoryDao.insert(conn, ash);

            auditService.record(conn, actor.getUserId(), "INABILITY_TO_RESPOND", "AMBULANCE_ASSIGNMENT",
                    assignmentId, prevCaseStatus.name(), CaseStatus.UNDER_REVIEW.name(), note);
        });
    }

    public void reportVehicleIssue(long ambulanceId, String issueNote, boolean markOutOfService) {
        User actor = AuthorizationGuard.requireRole(sessionContext, RoleType.AMBULANCE_PERSONNEL);
        String cleanIssue = InputValidator.requireNonBlank(issueNote, "Vehicle issue details", 450);

        txManager.inTransactionVoid(conn -> {
            AmbulancePersonnel personnel = personnelDao.findByUserId(conn, actor.getUserId())
                    .orElseThrow(() -> new NotFoundException("Ambulance personnel profile not found."));
            Ambulance amb = ambulanceDao.findByIdForUpdate(conn, ambulanceId)
                    .orElseThrow(() -> new NotFoundException("Ambulance not found."));
            if (amb.getAssignedPersonnelId() == null || amb.getAssignedPersonnelId() != personnel.getPersonnelId()) {
                throw new AuthorizationException("You can only report issues for your rostered ambulance.");
            }
            if (markOutOfService && assignmentDao.findActiveByAmbulanceId(conn, ambulanceId).isPresent()) {
                throw new BusinessRuleException(
                        "Active dispatch in progress. Use 'Report Unable to Respond' to release the case first.");
            }
            AmbulanceStatus prevStatus = amb.getOperationalStatus();
            if (markOutOfService) {
                amb.setOperationalStatus(AmbulanceStatus.OUT_OF_SERVICE);
            }
            amb.setNotes("[Crew Issue " + personnel.getEmployeeCode() + "] " + cleanIssue);
            ambulanceDao.updateDetails(conn, amb);
            auditService.record(conn, actor.getUserId(), "REPORT_VEHICLE_ISSUE", "AMBULANCE", ambulanceId,
                    prevStatus.name(), amb.getOperationalStatus().name(), cleanIssue);
        });
    }

    public void updateVehicleCondition(long ambulanceId, AmbulanceStatus targetStatus, String conditionNote) {
        User actor = AuthorizationGuard.requireRole(sessionContext, RoleType.AMBULANCE_PERSONNEL);
        if (targetStatus != AmbulanceStatus.AVAILABLE && targetStatus != AmbulanceStatus.OUT_OF_SERVICE) {
            throw new BusinessRuleException(
                    "Crew can only update vehicle condition between Available and Out of Service.");
        }
        String cleanNote = InputValidator.requireNonBlank(conditionNote, "Vehicle condition note", 450);

        txManager.inTransactionVoid(conn -> {
            AmbulancePersonnel personnel = personnelDao.findByUserId(conn, actor.getUserId())
                    .orElseThrow(() -> new NotFoundException("Ambulance personnel profile not found."));
            Ambulance amb = ambulanceDao.findByIdForUpdate(conn, ambulanceId)
                    .orElseThrow(() -> new NotFoundException("Ambulance not found."));
            if (amb.getAssignedPersonnelId() == null || amb.getAssignedPersonnelId() != personnel.getPersonnelId()) {
                throw new AuthorizationException("You can only update condition for your rostered ambulance.");
            }
            if (assignmentDao.findActiveByAmbulanceId(conn, ambulanceId).isPresent()) {
                throw new BusinessRuleException(
                        "Active dispatch in progress. Complete or release the mission before changing vehicle availability.");
            }
            AmbulanceStatus prevStatus = amb.getOperationalStatus();
            if (prevStatus != AmbulanceStatus.AVAILABLE && prevStatus != AmbulanceStatus.OUT_OF_SERVICE) {
                throw new BusinessRuleException(
                        "Cannot manually set condition while ambulance is in active mission status ("
                        + prevStatus.getDisplayName() + ").");
            }
            amb.setOperationalStatus(targetStatus);
            amb.setNotes("[Crew Update " + personnel.getEmployeeCode() + "] " + cleanNote);
            ambulanceDao.updateDetails(conn, amb);
            auditService.record(conn, actor.getUserId(), "UPDATE_VEHICLE_CONDITION", "AMBULANCE", ambulanceId,
                    prevStatus.name(), targetStatus.name(), cleanNote);
        });
    }

    private void verifyPersonnelOwnership(
            AmbulanceAssignment aa, Ambulance amb, AmbulancePersonnel personnel) {
        boolean assignedToAssignment = aa.getPersonnelId() != null
                && aa.getPersonnelId() == personnel.getPersonnelId();
        boolean assignedToVehicle = amb.getAssignedPersonnelId() != null
                && amb.getAssignedPersonnelId() == personnel.getPersonnelId();
        if (!assignedToAssignment && !assignedToVehicle) {
            throw new AuthorizationException("You are not assigned to this ambulance dispatch.");
        }
    }

    private boolean isAllowedCrewStep(CaseStatus current, CaseStatus target) {
        return switch (current) {
            case AMBULANCE_ASSIGNED -> target == CaseStatus.EN_ROUTE;
            case EN_ROUTE -> target == CaseStatus.ARRIVED;
            case ARRIVED -> target == CaseStatus.PATIENT_PICKED_UP;
            case PATIENT_PICKED_UP -> target == CaseStatus.HOSPITAL_ARRIVAL;
            case HOSPITAL_ARRIVAL -> target == CaseStatus.COMPLETED;
            default -> false;
        };
    }

    private AssignmentStatus mapCaseToAssignmentStatus(CaseStatus target) {
        return switch (target) {
            case EN_ROUTE -> AssignmentStatus.EN_ROUTE;
            case ARRIVED -> AssignmentStatus.ARRIVED;
            case PATIENT_PICKED_UP -> AssignmentStatus.PATIENT_PICKED_UP;
            case HOSPITAL_ARRIVAL -> AssignmentStatus.HOSPITAL_ARRIVAL;
            case COMPLETED -> AssignmentStatus.COMPLETED;
            default -> throw new IllegalArgumentException("Unsupported field case status: " + target);
        };
    }

    private AmbulanceStatus mapCaseToAmbulanceStatus(CaseStatus target) {
        return switch (target) {
            case EN_ROUTE -> AmbulanceStatus.EN_ROUTE;
            case ARRIVED -> AmbulanceStatus.AT_SCENE;
            case PATIENT_PICKED_UP, HOSPITAL_ARRIVAL -> AmbulanceStatus.TRANSPORTING_PATIENT;
            case COMPLETED -> AmbulanceStatus.AVAILABLE;
            default -> throw new IllegalArgumentException("Unsupported field case status: " + target);
        };
    }
}
