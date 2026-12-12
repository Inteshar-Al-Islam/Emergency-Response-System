package com.emergency.service.dispatch;

import com.emergency.config.TransactionManager;
import com.emergency.dao.dispatch.AmbulanceAssignmentDao;
import com.emergency.dao.dispatch.AmbulanceDao;
import com.emergency.dao.dispatch.AssignmentStatusHistoryDao;
import com.emergency.dao.dispatch.HospitalDao;
import com.emergency.dao.intake.CaseStatusHistoryDao;
import com.emergency.dao.intake.EmergencyCaseDao;
import com.emergency.dao.routing.DispatchRouteDao;
import com.emergency.exception.BusinessRuleException;
import com.emergency.exception.ConcurrencyConflictException;
import com.emergency.exception.NotFoundException;
import com.emergency.model.entity.Ambulance;
import com.emergency.model.entity.AmbulanceAssignment;
import com.emergency.model.entity.AssignmentStatusHistory;
import com.emergency.model.entity.CaseStatusHistory;
import com.emergency.model.entity.EmergencyCase;
import com.emergency.model.entity.Hospital;
import com.emergency.model.entity.User;
import com.emergency.model.enums.AmbulanceStatus;
import com.emergency.model.enums.AssignmentStatus;
import com.emergency.model.enums.CaseStatus;
import com.emergency.model.enums.RoleType;
import com.emergency.security.AuthorizationGuard;
import com.emergency.security.SessionContext;
import com.emergency.service.governance.AuditService;
import com.emergency.service.routing.RouteOptimizationService;
import com.emergency.validation.InputValidator;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Concurrency-safe central dispatch service using InnoDB transactions and FOR UPDATE row locks.
 * Consistent lock acquisition order: ambulances (ascending ID) -> emergency_cases.
 */
public class DispatchService {

    private final TransactionManager txManager;
    private final AmbulanceDao ambulanceDao;
    private final EmergencyCaseDao caseDao;
    private final AmbulanceAssignmentDao assignmentDao;
    private final HospitalDao hospitalDao;
    private final CaseStatusHistoryDao caseHistoryDao;
    private final AssignmentStatusHistoryDao assignmentHistoryDao;
    private final DispatchRouteDao dispatchRouteDao;
    private final RouteOptimizationService routeOptimizationService;
    private final AuditService auditService;
    private final SessionContext sessionContext;

    public DispatchService(
            TransactionManager txManager,
            AmbulanceDao ambulanceDao,
            EmergencyCaseDao caseDao,
            AmbulanceAssignmentDao assignmentDao,
            HospitalDao hospitalDao,
            CaseStatusHistoryDao caseHistoryDao,
            AssignmentStatusHistoryDao assignmentHistoryDao,
            DispatchRouteDao dispatchRouteDao,
            RouteOptimizationService routeOptimizationService,
            AuditService auditService,
            SessionContext sessionContext) {
        this.txManager = txManager;
        this.ambulanceDao = ambulanceDao;
        this.caseDao = caseDao;
        this.assignmentDao = assignmentDao;
        this.hospitalDao = hospitalDao;
        this.caseHistoryDao = caseHistoryDao;
        this.assignmentHistoryDao = assignmentHistoryDao;
        this.dispatchRouteDao = dispatchRouteDao;
        this.routeOptimizationService = routeOptimizationService;
        this.auditService = auditService;
        this.sessionContext = sessionContext;
    }

    public AmbulanceAssignment assignAmbulance(
            long caseId, long ambulanceId, Long destinationHospitalId, String notes) {
        User dispatcher = AuthorizationGuard.requireRole(sessionContext, RoleType.DISPATCHER);
        String cleanNote = InputValidator.optionalTrimmed(notes, "Dispatch notes", 500);

        return txManager.inTransaction(conn -> {
            // Step 1: Lock selected ambulance first
            Ambulance amb = ambulanceDao.findByIdForUpdate(conn, ambulanceId)
                    .orElseThrow(() -> new NotFoundException("Selected ambulance not found."));

            if (!amb.isActiveStatus()) {
                throw new BusinessRuleException("Selected ambulance " + amb.getRegistrationNumber() + " is inactive.");
            }
            if (amb.getOperationalStatus() != AmbulanceStatus.AVAILABLE
                    || assignmentDao.findActiveByAmbulanceId(conn, ambulanceId).isPresent()) {
                throw new ConcurrencyConflictException(
                        "Ambulance " + amb.getRegistrationNumber() + " is no longer available for dispatch.");
            }

            // Step 2: Lock emergency case
            EmergencyCase ec = caseDao.findByIdForUpdate(conn, caseId)
                    .orElseThrow(() -> new NotFoundException("Emergency case not found."));

            if (!ec.getCaseStatus().isEligibleForDispatch()) {
                throw new BusinessRuleException(
                        "Case " + ec.getCaseCode() + " is not eligible for assignment (status: "
                        + ec.getCaseStatus().getDisplayName() + ").");
            }
            if (assignmentDao.findActiveByCaseId(conn, caseId).isPresent()) {
                throw new ConcurrencyConflictException("Case " + ec.getCaseCode() + " already has an active assignment.");
            }

            Long effectiveHospitalId = ec.getDestinationHospitalId();
            if (destinationHospitalId != null && !destinationHospitalId.equals(effectiveHospitalId)) {
                throw new BusinessRuleException(
                        "Destination hospital is selected by the user or caller and cannot be changed by the dispatcher.");
            }
            Hospital destinationHospital = null;
            if (effectiveHospitalId != null) {
                destinationHospital = hospitalDao.findById(conn, effectiveHospitalId)
                        .orElseThrow(() -> new NotFoundException("Selected destination hospital not found."));
                if (!destinationHospital.isActiveStatus()) {
                    throw new BusinessRuleException("Selected hospital is inactive.");
                }
            }

            // Step 3: Create assignment and update vehicle + case atomically
            AmbulanceAssignment assignment = new AmbulanceAssignment();
            assignment.setCaseId(caseId);
            assignment.setAmbulanceId(ambulanceId);
            assignment.setDispatcherId(dispatcher.getUserId());
            assignment.setPersonnelId(amb.getAssignedPersonnelId());
            assignment.setDestinationHospitalId(effectiveHospitalId);
            assignment.setAssignmentStatus(AssignmentStatus.ASSIGNED);
            long assignmentId = assignmentDao.insert(conn, assignment);

            ambulanceDao.updateOperationalStatus(conn, ambulanceId, AmbulanceStatus.ASSIGNED);

            CaseStatus previousCaseStatus = ec.getCaseStatus();
            caseDao.updateStatus(conn, caseId, CaseStatus.AMBULANCE_ASSIGNED, null);

            String routeSummary = persistPlannedRoute(conn, assignmentId, ec, amb, destinationHospital);
            String dispatchDetail = "Assigned ambulance " + amb.getRegistrationNumber()
                    + (destinationHospital != null ? " -> " + destinationHospital.getHospitalName() : "")
                    + routeSummary
                    + (cleanNote != null ? " (" + cleanNote + ")" : "");

            CaseStatusHistory csh = new CaseStatusHistory();
            csh.setCaseId(caseId);
            csh.setFromStatus(previousCaseStatus.name());
            csh.setToStatus(CaseStatus.AMBULANCE_ASSIGNED.name());
            csh.setFromSeverity(ec.getSeverityLevel());
            csh.setToSeverity(ec.getSeverityLevel());
            csh.setChangedByUserId(dispatcher.getUserId());
            csh.setChangeNote(dispatchDetail);
            caseHistoryDao.insert(conn, csh);

            AssignmentStatusHistory ash = new AssignmentStatusHistory();
            ash.setAssignmentId(assignmentId);
            ash.setFromStatus(null);
            ash.setToStatus(AssignmentStatus.ASSIGNED.name());
            ash.setChangedByUserId(dispatcher.getUserId());
            ash.setNotes(dispatchDetail);
            assignmentHistoryDao.insert(conn, ash);

            auditService.record(conn, dispatcher.getUserId(), "ASSIGN_AMBULANCE", "AMBULANCE_ASSIGNMENT", assignmentId,
                    previousCaseStatus.name(), amb.getRegistrationNumber(), dispatchDetail);

            return assignmentDao.findById(conn, assignmentId).orElse(assignment);
        });
    }

    public AmbulanceAssignment reassignAmbulance(
            long caseId, long newAmbulanceId, Long destinationHospitalId, String reason) {
        User dispatcher = AuthorizationGuard.requireRole(sessionContext, RoleType.DISPATCHER);
        String cleanReason = InputValidator.requireNonBlank(reason, "Reassignment reason", 500);

        return txManager.inTransaction(conn -> {
            AmbulanceAssignment currentAssign = assignmentDao.findActiveByCaseId(conn, caseId)
                    .orElseThrow(() -> new BusinessRuleException("Case has no active assignment to reassign."));

            long oldAmbulanceId = currentAssign.getAmbulanceId();
            if (oldAmbulanceId == newAmbulanceId) {
                throw new BusinessRuleException("Select a different ambulance to reassign.");
            }

            // Lock both ambulances in ascending ID order to avoid deadlocks
            long firstLock = Math.min(oldAmbulanceId, newAmbulanceId);
            long secondLock = Math.max(oldAmbulanceId, newAmbulanceId);
            Ambulance firstAmb = ambulanceDao.findByIdForUpdate(conn, firstLock)
                    .orElseThrow(() -> new NotFoundException("Ambulance not found."));
            Ambulance secondAmb = ambulanceDao.findByIdForUpdate(conn, secondLock)
                    .orElseThrow(() -> new NotFoundException("Ambulance not found."));

            Ambulance oldAmb = (oldAmbulanceId == firstLock) ? firstAmb : secondAmb;
            Ambulance newAmb = (newAmbulanceId == firstLock) ? firstAmb : secondAmb;

            if (!newAmb.isActiveStatus()
                    || newAmb.getOperationalStatus() != AmbulanceStatus.AVAILABLE
                    || assignmentDao.findActiveByAmbulanceId(conn, newAmbulanceId).isPresent()) {
                throw new ConcurrencyConflictException(
                        "Replacement ambulance " + newAmb.getRegistrationNumber() + " is not available.");
            }

            EmergencyCase ec = caseDao.findByIdForUpdate(conn, caseId)
                    .orElseThrow(() -> new NotFoundException("Emergency case not found."));
            if (!ec.getCaseStatus().isEligibleForReassignment()) {
                throw new BusinessRuleException(
                        "Reassignment is only permitted when status is Ambulance Assigned or En Route.");
            }

            // Re-verify active assignment after locks
            AmbulanceAssignment verifiedActive = assignmentDao.findActiveByCaseId(conn, caseId)
                    .orElseThrow(() -> new ConcurrencyConflictException("Active assignment changed concurrently."));
            if (verifiedActive.getAssignmentId() != currentAssign.getAssignmentId()) {
                throw new ConcurrencyConflictException("Assignment was modified by another dispatcher.");
            }

            Long effectiveHospitalId = ec.getDestinationHospitalId();
            if (destinationHospitalId != null && !destinationHospitalId.equals(effectiveHospitalId)) {
                throw new BusinessRuleException(
                        "Destination hospital is selected by the user or caller and cannot be changed by the dispatcher.");
            }
            Hospital targetHospital = null;
            if (effectiveHospitalId != null) {
                targetHospital = hospitalDao.findById(conn, effectiveHospitalId).orElse(null);
            }

            // Release old assignment and vehicle
            Instant now = Instant.now();
            assignmentDao.updateProgress(conn, verifiedActive.getAssignmentId(),
                    AssignmentStatus.REASSIGNED, null, now, cleanReason);
            ambulanceDao.updateOperationalStatus(conn, oldAmbulanceId, AmbulanceStatus.AVAILABLE);

            AssignmentStatusHistory oldAsh = new AssignmentStatusHistory();
            oldAsh.setAssignmentId(verifiedActive.getAssignmentId());
            oldAsh.setFromStatus(verifiedActive.getAssignmentStatus().name());
            oldAsh.setToStatus(AssignmentStatus.REASSIGNED.name());
            oldAsh.setChangedByUserId(dispatcher.getUserId());
            oldAsh.setNotes("Reassigned to " + newAmb.getRegistrationNumber() + ": " + cleanReason);
            assignmentHistoryDao.insert(conn, oldAsh);

            // Create new active assignment preserving user/caller hospital selection
            AmbulanceAssignment nextAssign = new AmbulanceAssignment();
            nextAssign.setCaseId(caseId);
            nextAssign.setAmbulanceId(newAmbulanceId);
            nextAssign.setDispatcherId(dispatcher.getUserId());
            nextAssign.setPersonnelId(newAmb.getAssignedPersonnelId());
            nextAssign.setDestinationHospitalId(effectiveHospitalId);
            nextAssign.setAssignmentStatus(AssignmentStatus.ASSIGNED);
            long nextId = assignmentDao.insert(conn, nextAssign);

            ambulanceDao.updateOperationalStatus(conn, newAmbulanceId, AmbulanceStatus.ASSIGNED);
            CaseStatus prevCaseStatus = ec.getCaseStatus();
            caseDao.updateStatus(conn, caseId, CaseStatus.AMBULANCE_ASSIGNED, null);

            String routeSummary = persistPlannedRoute(conn, nextId, ec, newAmb, targetHospital);

            CaseStatusHistory csh = new CaseStatusHistory();
            csh.setCaseId(caseId);
            csh.setFromStatus(prevCaseStatus.name());
            csh.setToStatus(CaseStatus.AMBULANCE_ASSIGNED.name());
            csh.setFromSeverity(ec.getSeverityLevel());
            csh.setToSeverity(ec.getSeverityLevel());
            csh.setChangedByUserId(dispatcher.getUserId());
            csh.setChangeNote("Reassigned from " + oldAmb.getRegistrationNumber()
                    + " to " + newAmb.getRegistrationNumber() + routeSummary + ": " + cleanReason);
            caseHistoryDao.insert(conn, csh);

            AssignmentStatusHistory newAsh = new AssignmentStatusHistory();
            newAsh.setAssignmentId(nextId);
            newAsh.setFromStatus(null);
            newAsh.setToStatus(AssignmentStatus.ASSIGNED.name());
            newAsh.setChangedByUserId(dispatcher.getUserId());
            newAsh.setNotes("Replacement assignment" + routeSummary + ": " + cleanReason);
            assignmentHistoryDao.insert(conn, newAsh);

            auditService.record(conn, dispatcher.getUserId(), "REASSIGN_AMBULANCE", "AMBULANCE_ASSIGNMENT", nextId,
                    oldAmb.getRegistrationNumber(), newAmb.getRegistrationNumber(), cleanReason);

            return assignmentDao.findById(conn, nextId).orElse(nextAssign);
        });
    }

    public List<AmbulanceAssignment> getActiveAssignments() {
        AuthorizationGuard.requireRole(sessionContext, RoleType.DISPATCHER, RoleType.ADMIN);
        return txManager.inReadOnly(assignmentDao::findActiveAssignments);
    }

    public List<AmbulanceAssignment> getAssignmentsForCase(long caseId) {
        AuthorizationGuard.requireAuthenticated(sessionContext);
        return txManager.inReadOnly(conn -> assignmentDao.findByCaseId(conn, caseId));
    }

    private String persistPlannedRoute(
            Connection conn, long assignmentId, EmergencyCase ec, Ambulance amb, Hospital hospital)
            throws SQLException {
        Optional<RouteOptimizationService.RoutePlan> planOpt =
                routeOptimizationService.computeRoutePlanInConnection(conn, ec, amb, hospital);
        if (planOpt.isEmpty()) {
            return "";
        }
        RouteOptimizationService.RoutePlan plan = planOpt.get();
        plan.route().setAssignmentId(assignmentId);
        dispatchRouteDao.insertRouteWithSteps(conn, plan.route(), plan.steps());
        return String.format(Locale.ROOT, " [Dijkstra Route: %.2f km, %.1f min]",
                plan.route().getTotalDistanceKm(), plan.route().getEstimatedMinutes());
    }
}
