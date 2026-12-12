package com.emergency.service.intake;

import com.emergency.config.TransactionManager;
import com.emergency.dao.auth.UserDao;
import com.emergency.dao.dispatch.AmbulanceAssignmentDao;
import com.emergency.dao.dispatch.AmbulanceDao;
import com.emergency.dao.dispatch.AssignmentStatusHistoryDao;
import com.emergency.dao.dispatch.HospitalDao;
import com.emergency.dao.governance.AccountRiskDao;
import com.emergency.dao.governance.MisuseRecordDao;
import com.emergency.dao.intake.CaseStatusHistoryDao;
import com.emergency.dao.intake.EmergencyCaseDao;
import com.emergency.exception.AuthorizationException;
import com.emergency.exception.BusinessRuleException;
import com.emergency.exception.NotFoundException;
import com.emergency.model.entity.AccountRisk;
import com.emergency.model.entity.AmbulanceAssignment;
import com.emergency.model.entity.AssignmentStatusHistory;
import com.emergency.model.entity.CaseStatusHistory;
import com.emergency.model.entity.EmergencyCase;
import com.emergency.model.entity.Hospital;
import com.emergency.model.entity.MisuseRecord;
import com.emergency.model.entity.User;
import com.emergency.model.enums.AccountStatus;
import com.emergency.model.enums.AmbulanceStatus;
import com.emergency.model.enums.AssignmentStatus;
import com.emergency.model.enums.CaseStatus;
import com.emergency.model.enums.EmergencyCategory;
import com.emergency.model.enums.MisuseDecision;
import com.emergency.model.enums.OperationalZone;
import com.emergency.model.enums.ReviewStatus;
import com.emergency.model.enums.RiskLevel;
import com.emergency.model.enums.RoleType;
import com.emergency.model.enums.SourceType;
import com.emergency.security.AuthorizationGuard;
import com.emergency.security.SessionContext;
import com.emergency.service.governance.AuditService;
import com.emergency.validation.InputValidator;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

/**
 * Authoritative service for shared emergency case intake (APP), history, cancellation, and dispatcher review/closure.
 */
public class EmergencyService {

    private final TransactionManager txManager;
    private final EmergencyCaseDao caseDao;
    private final CaseStatusHistoryDao caseHistoryDao;
    private final AmbulanceAssignmentDao assignmentDao;
    private final AssignmentStatusHistoryDao assignmentHistoryDao;
    private final AmbulanceDao ambulanceDao;
    private final HospitalDao hospitalDao;
    private final UserDao userDao;
    private final AccountRiskDao accountRiskDao;
    private final MisuseRecordDao misuseRecordDao;
    private final AuditService auditService;
    private final SessionContext sessionContext;

    public record AppRequestCommand(
            String callerName,
            String callerPhone,
            String patientName,
            Integer patientAge,
            boolean requestedForOther,
            EmergencyCategory emergencyCategory,
            String conditionDescription,
            int initialSeverity,
            OperationalZone operationalZone,
            String location,
            String landmark,
            Long destinationHospitalId
    ) {
        public AppRequestCommand(
                String callerName,
                String callerPhone,
                String patientName,
                Integer patientAge,
                boolean requestedForOther,
                EmergencyCategory emergencyCategory,
                String conditionDescription,
                int initialSeverity,
                OperationalZone operationalZone,
                String location,
                String landmark) {
            this(callerName, callerPhone, patientName, patientAge, requestedForOther,
                    emergencyCategory, conditionDescription, initialSeverity,
                    operationalZone, location, landmark, null);
        }
    }

    public EmergencyService(
            TransactionManager txManager,
            EmergencyCaseDao caseDao,
            CaseStatusHistoryDao caseHistoryDao,
            AmbulanceAssignmentDao assignmentDao,
            AssignmentStatusHistoryDao assignmentHistoryDao,
            AmbulanceDao ambulanceDao,
            HospitalDao hospitalDao,
            UserDao userDao,
            AccountRiskDao accountRiskDao,
            MisuseRecordDao misuseRecordDao,
            AuditService auditService,
            SessionContext sessionContext) {
        this.txManager = txManager;
        this.caseDao = caseDao;
        this.caseHistoryDao = caseHistoryDao;
        this.assignmentDao = assignmentDao;
        this.assignmentHistoryDao = assignmentHistoryDao;
        this.ambulanceDao = ambulanceDao;
        this.hospitalDao = hospitalDao;
        this.userDao = userDao;
        this.accountRiskDao = accountRiskDao;
        this.misuseRecordDao = misuseRecordDao;
        this.auditService = auditService;
        this.sessionContext = sessionContext;
    }

    public EmergencyCase createAppRequest(AppRequestCommand cmd) {
        User sessionUser = AuthorizationGuard.requireRole(sessionContext, RoleType.PUBLIC_USER);
        InputValidator.requireNonNull(cmd, "Emergency request");
        String cleanCallerName = InputValidator.requireNonBlank(cmd.callerName(), "Caller name", 120);
        String cleanCallerPhone = InputValidator.requirePhone(cmd.callerPhone(), "Caller phone");
        String cleanPatientName = InputValidator.requireNonBlank(cmd.patientName(), "Patient name", 120);
        Integer validAge = InputValidator.optionalAge(cmd.patientAge());
        InputValidator.requireNonNull(cmd.emergencyCategory(), "Emergency category");
        String cleanCondition = InputValidator.requireNonBlank(cmd.conditionDescription(), "Reported condition", 1000);
        int validSeverity = InputValidator.requireSeverity(cmd.initialSeverity());
        InputValidator.requireNonNull(cmd.operationalZone(), "Operational zone");
        String cleanLocation = InputValidator.requireNonBlank(cmd.location(), "Location", 255);
        String cleanLandmark = InputValidator.requireNonBlank(cmd.landmark(), "Landmark", 255);

        return txManager.inTransaction(conn -> {
            User dbUser = userDao.findById(conn, sessionUser.getUserId())
                    .orElseThrow(() -> new AuthorizationException("User account not found."));
            if (dbUser.getAccountStatus() == AccountStatus.DEACTIVATED) {
                throw new AuthorizationException("Your account is deactivated.");
            }
            Optional<AccountRisk> riskOpt = accountRiskDao.findByUserId(conn, dbUser.getUserId());
            if (dbUser.getAccountStatus() == AccountStatus.SUSPENDED
                    || (riskOpt.isPresent() && riskOpt.get().getRiskLevel() == RiskLevel.SUSPENDED)) {
                String reason = riskOpt.map(AccountRisk::getRestrictionReason).orElse("App privileges suspended by admin review.");
                throw new BusinessRuleException(
                        "App request rejected: your app privileges are currently suspended (" + reason
                        + "). For urgent emergencies, please call the telephone hotline immediately.");
            }

            // Duplicate submission protection for rapid repeated submissions at same location
            Instant recentWindow = Instant.now().minus(10, ChronoUnit.MINUTES);
            List<EmergencyCase> recentDupes = caseDao.findRecentActiveByRequesterAndLocation(
                    conn, dbUser.getUserId(), cmd.operationalZone(), cleanLocation, recentWindow);
            if (!recentDupes.isEmpty()) {
                throw new BusinessRuleException(
                        "An active emergency request already exists for this location ("
                        + recentDupes.get(0).getCaseCode() + "). Please track that request instead.");
            }

            Hospital selectedHospital = null;
            if (cmd.destinationHospitalId() != null) {
                selectedHospital = hospitalDao.findById(conn, cmd.destinationHospitalId())
                        .orElseThrow(() -> new NotFoundException("Selected destination hospital not found."));
                if (!selectedHospital.isActiveStatus()) {
                    throw new BusinessRuleException("Selected destination hospital is inactive.");
                }
            }

            EmergencyCase ec = new EmergencyCase();
            ec.setRequesterUserId(dbUser.getUserId());
            ec.setOperatorUserId(null);
            ec.setSourceType(SourceType.APP);
            ec.setCallerName(cleanCallerName);
            ec.setCallerPhone(cleanCallerPhone);
            ec.setPatientName(cleanPatientName);
            ec.setPatientAge(validAge);
            ec.setRequestedForOther(cmd.requestedForOther());
            ec.setEmergencyCategory(cmd.emergencyCategory());
            ec.setConditionDescription(cleanCondition);
            ec.setSeverityLevel(validSeverity);
            ec.setOperationalZone(cmd.operationalZone());
            ec.setLocation(cleanLocation);
            ec.setLandmark(cleanLandmark);
            ec.setDestinationHospitalId(selectedHospital != null ? selectedHospital.getHospitalId() : null);
            ec.setCaseStatus(CaseStatus.SUBMITTED);
            long caseId = caseDao.insert(conn, ec);

            CaseStatusHistory history = new CaseStatusHistory();
            history.setCaseId(caseId);
            history.setFromStatus(null);
            history.setToStatus(CaseStatus.SUBMITTED.name());
            history.setFromSeverity(null);
            history.setToSeverity(validSeverity);
            history.setChangedByUserId(dbUser.getUserId());
            history.setChangeNote("Submitted via Public User App"
                    + (selectedHospital != null ? " (Preferred Hospital: " + selectedHospital.getHospitalName() + ")" : ""));
            caseHistoryDao.insert(conn, history);

            auditService.record(conn, dbUser.getUserId(), "CREATE_APP_CASE", "EMERGENCY_CASE", caseId,
                    null, ec.getCaseCode(), "Created APP emergency case in " + cmd.operationalZone().name());
            return caseDao.findById(conn, caseId).orElse(ec);
        });
    }

    public List<EmergencyCase> getMyCases() {
        User publicUser = AuthorizationGuard.requireRole(sessionContext, RoleType.PUBLIC_USER);
        return txManager.inReadOnly(conn -> caseDao.findByRequesterUserId(conn, publicUser.getUserId()));
    }

    public EmergencyCase getCaseDetails(long caseId) {
        User actor = AuthorizationGuard.requireAuthenticated(sessionContext);
        return txManager.inReadOnly(conn -> {
            EmergencyCase ec = caseDao.findById(conn, caseId)
                    .orElseThrow(() -> new NotFoundException("Emergency case not found."));
            if (actor.getRoleType() == RoleType.PUBLIC_USER) {
                if (ec.getRequesterUserId() == null || ec.getRequesterUserId() != actor.getUserId()) {
                    throw new AuthorizationException("You may only view your own emergency requests.");
                }
            }
            return ec;
        });
    }

    public List<CaseStatusHistory> getCaseHistory(long caseId) {
        User actor = AuthorizationGuard.requireAuthenticated(sessionContext);
        return txManager.inReadOnly(conn -> {
            EmergencyCase ec = caseDao.findById(conn, caseId)
                    .orElseThrow(() -> new NotFoundException("Emergency case not found."));
            if (actor.getRoleType() == RoleType.PUBLIC_USER) {
                if (ec.getRequesterUserId() == null || ec.getRequesterUserId() != actor.getUserId()) {
                    throw new AuthorizationException("You may only view history for your own emergency requests.");
                }
            }
            return caseHistoryDao.findByCaseId(conn, caseId);
        });
    }

    public List<CaseStatusHistory> getRecentStatusChanges(int limit) {
        AuthorizationGuard.requireRole(sessionContext, RoleType.DISPATCHER, RoleType.ADMIN);
        int bounded = Math.max(1, Math.min(limit, 100));
        return txManager.inReadOnly(conn -> caseHistoryDao.findRecent(conn, bounded));
    }

    public void cancelByPublicUser(long caseId, String reason) {
        User publicUser = AuthorizationGuard.requireRole(sessionContext, RoleType.PUBLIC_USER);
        String cleanReason = InputValidator.requireNonBlank(reason, "Cancellation reason", 500);

        txManager.inTransactionVoid(conn -> {
            // Lock ambulance before case to maintain global deadlock-free lock hierarchy.
            Optional<AmbulanceAssignment> initialAssignOpt = assignmentDao.findActiveByCaseId(conn, caseId);
            if (initialAssignOpt.isPresent()) {
                ambulanceDao.findByIdForUpdate(conn, initialAssignOpt.get().getAmbulanceId());
            }

            EmergencyCase ec = caseDao.findByIdForUpdate(conn, caseId)
                    .orElseThrow(() -> new NotFoundException("Emergency case not found."));
            if (ec.getRequesterUserId() == null || ec.getRequesterUserId() != publicUser.getUserId()) {
                throw new AuthorizationException("You may only cancel your own emergency request.");
            }
            if (!ec.getCaseStatus().isPublicCancelAllowed()) {
                throw new BusinessRuleException(
                        "Cannot cancel case in status " + ec.getCaseStatus().getDisplayName()
                        + ". Once an ambulance is en route, contact the control center by phone.");
            }

            Optional<AmbulanceAssignment> activeAssignOpt = assignmentDao.findActiveByCaseId(conn, caseId);
            if (activeAssignOpt.isPresent()) {
                AmbulanceAssignment aa = activeAssignOpt.get();
                if (initialAssignOpt.isEmpty() || initialAssignOpt.get().getAmbulanceId() != aa.getAmbulanceId()) {
                    ambulanceDao.findByIdForUpdate(conn, aa.getAmbulanceId());
                }
                assignmentDao.updateProgress(
                        conn, aa.getAssignmentId(), AssignmentStatus.CANCELLED, null, Instant.now(), cleanReason);
                ambulanceDao.updateOperationalStatus(conn, aa.getAmbulanceId(), AmbulanceStatus.AVAILABLE);

                AssignmentStatusHistory ash = new AssignmentStatusHistory();
                ash.setAssignmentId(aa.getAssignmentId());
                ash.setFromStatus(aa.getAssignmentStatus().name());
                ash.setToStatus(AssignmentStatus.CANCELLED.name());
                ash.setChangedByUserId(publicUser.getUserId());
                ash.setNotes("Cancelled by requester: " + cleanReason);
                assignmentHistoryDao.insert(conn, ash);
            }

            CaseStatus previous = ec.getCaseStatus();
            caseDao.updateStatus(conn, caseId, CaseStatus.CANCELLED, cleanReason);

            CaseStatusHistory csh = new CaseStatusHistory();
            csh.setCaseId(caseId);
            csh.setFromStatus(previous.name());
            csh.setToStatus(CaseStatus.CANCELLED.name());
            csh.setFromSeverity(ec.getSeverityLevel());
            csh.setToSeverity(ec.getSeverityLevel());
            csh.setChangedByUserId(publicUser.getUserId());
            csh.setChangeNote("Cancelled by requester: " + cleanReason);
            caseHistoryDao.insert(conn, csh);

            auditService.record(conn, publicUser.getUserId(), "PUBLIC_CANCEL_CASE", "EMERGENCY_CASE", caseId,
                    previous.name(), CaseStatus.CANCELLED.name(), cleanReason);

            // Pattern monitoring: repeated recent cancellations trigger review (YELLOW), never automatic rejection.
            int recentCancels = caseDao.countRecentCancellationsByRequester(
                    conn, publicUser.getUserId(), Instant.now().minus(7, ChronoUnit.DAYS));
            if (recentCancels >= 3) {
                AccountRisk risk = accountRiskDao.findByUserId(conn, publicUser.getUserId()).orElseGet(() -> {
                    AccountRisk fresh = new AccountRisk();
                    fresh.setUserId(publicUser.getUserId());
                    fresh.setRiskLevel(RiskLevel.GREEN);
                    fresh.setConfirmedMisuseCount(0);
                    fresh.setReviewStatus(ReviewStatus.NONE);
                    return fresh;
                });
                if (risk.getRiskLevel() == RiskLevel.GREEN) {
                    risk.setRiskLevel(RiskLevel.YELLOW);
                    risk.setReviewStatus(ReviewStatus.PENDING_REVIEW);
                    risk.setRestrictionReason("3+ cancellations within 7 days; flagged for admin verification.");
                    accountRiskDao.upsert(conn, risk);

                    MisuseRecord mr = new MisuseRecord();
                    mr.setUserId(publicUser.getUserId());
                    mr.setCaseId(caseId);
                    mr.setReportedByUserId(null);
                    mr.setReason("Repeated recent cancellations");
                    mr.setEvidenceNotes("System pattern flag: " + recentCancels + " cancellations in 7 days.");
                    mr.setDecision(MisuseDecision.PENDING);
                    misuseRecordDao.insert(conn, mr);

                    auditService.record(conn, publicUser.getUserId(), "RISK_PATTERN_FLAG", "USER", publicUser.getUserId(),
                            RiskLevel.GREEN.name(), RiskLevel.YELLOW.name(), "Repeated cancellations flagged for admin review");
                }
            }
        });
    }

    public void beginReview(long caseId) {
        User dispatcher = AuthorizationGuard.requireRole(sessionContext, RoleType.DISPATCHER);
        txManager.inTransactionVoid(conn -> {
            EmergencyCase ec = caseDao.findByIdForUpdate(conn, caseId)
                    .orElseThrow(() -> new NotFoundException("Emergency case not found."));
            CaseStatus current = ec.getCaseStatus();
            if (current == CaseStatus.UNDER_REVIEW) {
                return;
            }
            if (!current.canTransitionTo(CaseStatus.UNDER_REVIEW)) {
                throw new BusinessRuleException("Case in status " + current.getDisplayName() + " cannot move to Under Review.");
            }
            caseDao.updateStatus(conn, caseId, CaseStatus.UNDER_REVIEW, null);

            CaseStatusHistory csh = new CaseStatusHistory();
            csh.setCaseId(caseId);
            csh.setFromStatus(current.name());
            csh.setToStatus(CaseStatus.UNDER_REVIEW.name());
            csh.setFromSeverity(ec.getSeverityLevel());
            csh.setToSeverity(ec.getSeverityLevel());
            csh.setChangedByUserId(dispatcher.getUserId());
            csh.setChangeNote("Dispatcher opened review");
            caseHistoryDao.insert(conn, csh);

            auditService.record(conn, dispatcher.getUserId(), "CASE_REVIEW", "EMERGENCY_CASE", caseId,
                    current.name(), CaseStatus.UNDER_REVIEW.name(), "Dispatcher opened review");
        });
    }

    public void markUnavailable(long caseId, String reason) {
        User dispatcher = AuthorizationGuard.requireRole(sessionContext, RoleType.DISPATCHER);
        String cleanReason = InputValidator.requireNonBlank(reason, "Unavailability reason", 500);

        txManager.inTransactionVoid(conn -> {
            EmergencyCase ec = caseDao.findByIdForUpdate(conn, caseId)
                    .orElseThrow(() -> new NotFoundException("Emergency case not found."));
            CaseStatus current = ec.getCaseStatus();
            if (current == CaseStatus.SUBMITTED) {
                current = CaseStatus.UNDER_REVIEW;
            }
            if (ec.getCaseStatus() != CaseStatus.SUBMITTED && ec.getCaseStatus() != CaseStatus.UNDER_REVIEW) {
                throw new BusinessRuleException("Only Submitted or Under Review cases can be marked Unavailable.");
            }
            caseDao.updateStatus(conn, caseId, CaseStatus.UNAVAILABLE, null);

            CaseStatusHistory csh = new CaseStatusHistory();
            csh.setCaseId(caseId);
            csh.setFromStatus(ec.getCaseStatus().name());
            csh.setToStatus(CaseStatus.UNAVAILABLE.name());
            csh.setFromSeverity(ec.getSeverityLevel());
            csh.setToSeverity(ec.getSeverityLevel());
            csh.setChangedByUserId(dispatcher.getUserId());
            csh.setChangeNote(cleanReason);
            caseHistoryDao.insert(conn, csh);

            auditService.record(conn, dispatcher.getUserId(), "CASE_UNAVAILABLE", "EMERGENCY_CASE", caseId,
                    ec.getCaseStatus().name(), CaseStatus.UNAVAILABLE.name(), cleanReason);
        });
    }

    public void closeCompletedCase(long caseId, String note) {
        User dispatcher = AuthorizationGuard.requireRole(sessionContext, RoleType.DISPATCHER);
        String cleanNote = InputValidator.optionalTrimmed(note, "Closure note", 500);
        String effectiveNote = cleanNote == null ? "Closed by dispatcher after hospital arrival" : cleanNote;

        txManager.inTransactionVoid(conn -> {
            Optional<AmbulanceAssignment> initialAssignOpt = assignmentDao.findActiveByCaseId(conn, caseId);
            if (initialAssignOpt.isPresent()) {
                ambulanceDao.findByIdForUpdate(conn, initialAssignOpt.get().getAmbulanceId());
            }

            EmergencyCase ec = caseDao.findByIdForUpdate(conn, caseId)
                    .orElseThrow(() -> new NotFoundException("Emergency case not found."));
            if (!ec.getCaseStatus().canTransitionTo(CaseStatus.COMPLETED)) {
                throw new BusinessRuleException(
                        "Case can only be completed from Hospital Arrival (current: " + ec.getCaseStatus().getDisplayName() + ").");
            }

            Optional<AmbulanceAssignment> activeAssign = assignmentDao.findActiveByCaseId(conn, caseId);
            if (activeAssign.isPresent()) {
                AmbulanceAssignment aa = activeAssign.get();
                if (initialAssignOpt.isEmpty() || initialAssignOpt.get().getAmbulanceId() != aa.getAmbulanceId()) {
                    ambulanceDao.findByIdForUpdate(conn, aa.getAmbulanceId());
                }
                assignmentDao.updateProgress(
                        conn, aa.getAssignmentId(), AssignmentStatus.COMPLETED, null, Instant.now(), effectiveNote);
                ambulanceDao.updateOperationalStatus(conn, aa.getAmbulanceId(), AmbulanceStatus.AVAILABLE);

                AssignmentStatusHistory ash = new AssignmentStatusHistory();
                ash.setAssignmentId(aa.getAssignmentId());
                ash.setFromStatus(aa.getAssignmentStatus().name());
                ash.setToStatus(AssignmentStatus.COMPLETED.name());
                ash.setChangedByUserId(dispatcher.getUserId());
                ash.setNotes(effectiveNote);
                assignmentHistoryDao.insert(conn, ash);
            }

            caseDao.updateStatus(conn, caseId, CaseStatus.COMPLETED, null);
            CaseStatusHistory csh = new CaseStatusHistory();
            csh.setCaseId(caseId);
            csh.setFromStatus(ec.getCaseStatus().name());
            csh.setToStatus(CaseStatus.COMPLETED.name());
            csh.setFromSeverity(ec.getSeverityLevel());
            csh.setToSeverity(ec.getSeverityLevel());
            csh.setChangedByUserId(dispatcher.getUserId());
            csh.setChangeNote(effectiveNote);
            caseHistoryDao.insert(conn, csh);

            auditService.record(conn, dispatcher.getUserId(), "CASE_COMPLETED", "EMERGENCY_CASE", caseId,
                    ec.getCaseStatus().name(), CaseStatus.COMPLETED.name(), effectiveNote);
        });
    }
}
