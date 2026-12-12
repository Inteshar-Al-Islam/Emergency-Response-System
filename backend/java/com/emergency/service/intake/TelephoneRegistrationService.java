package com.emergency.service.intake;

import com.emergency.config.TransactionManager;
import com.emergency.dao.dispatch.HospitalDao;
import com.emergency.dao.intake.CaseStatusHistoryDao;
import com.emergency.dao.intake.EmergencyCaseDao;
import com.emergency.exception.BusinessRuleException;
import com.emergency.exception.NotFoundException;
import com.emergency.model.entity.CaseStatusHistory;
import com.emergency.model.entity.EmergencyCase;
import com.emergency.model.entity.Hospital;
import com.emergency.model.entity.User;
import com.emergency.model.enums.CaseStatus;
import com.emergency.model.enums.EmergencyCategory;
import com.emergency.model.enums.OperationalZone;
import com.emergency.model.enums.RoleType;
import com.emergency.model.enums.SourceType;
import com.emergency.security.AuthorizationGuard;
import com.emergency.security.SessionContext;
import com.emergency.service.governance.AuditService;
import com.emergency.validation.InputValidator;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Telephone hotline case intake entering the exact same EmergencyCase entity and queue as APP requests.
 */
public class TelephoneRegistrationService {

    private final TransactionManager txManager;
    private final EmergencyCaseDao caseDao;
    private final CaseStatusHistoryDao caseHistoryDao;
    private final HospitalDao hospitalDao;
    private final AuditService auditService;
    private final SessionContext sessionContext;

    public record PhoneCaseCommand(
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
            boolean flagSuspicious,
            String suspiciousReason,
            boolean confirmDistinctDespiteMatch,
            Long destinationHospitalId
    ) {
        public PhoneCaseCommand(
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
                boolean flagSuspicious,
                String suspiciousReason,
                boolean confirmDistinctDespiteMatch) {
            this(callerName, callerPhone, patientName, patientAge, requestedForOther,
                    emergencyCategory, conditionDescription, initialSeverity, operationalZone,
                    location, landmark, flagSuspicious, suspiciousReason,
                    confirmDistinctDespiteMatch, null);
        }
    }

    public TelephoneRegistrationService(
            TransactionManager txManager,
            EmergencyCaseDao caseDao,
            CaseStatusHistoryDao caseHistoryDao,
            HospitalDao hospitalDao,
            AuditService auditService,
            SessionContext sessionContext) {
        this.txManager = txManager;
        this.caseDao = caseDao;
        this.caseHistoryDao = caseHistoryDao;
        this.hospitalDao = hospitalDao;
        this.auditService = auditService;
        this.sessionContext = sessionContext;
    }

    public List<EmergencyCase> findPotentialDuplicates(String callerPhone) {
        AuthorizationGuard.requireRole(sessionContext, RoleType.CALL_OPERATOR, RoleType.DISPATCHER);
        String cleanPhone = InputValidator.requirePhone(callerPhone, "Caller phone");
        Instant since = Instant.now().minus(2, ChronoUnit.HOURS);
        return txManager.inReadOnly(conn -> caseDao.findRecentActiveByPhone(conn, cleanPhone, since));
    }

    public List<EmergencyCase> getMyRegisteredCalls() {
        User operator = AuthorizationGuard.requireRole(sessionContext, RoleType.CALL_OPERATOR);
        return txManager.inReadOnly(conn -> caseDao.findByOperatorUserId(conn, operator.getUserId()));
    }

    public EmergencyCase registerTelephoneCase(PhoneCaseCommand cmd) {
        User operator = AuthorizationGuard.requireRole(sessionContext, RoleType.CALL_OPERATOR);
        InputValidator.requireNonNull(cmd, "Telephone case input");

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

        String suspiciousNote = null;
        if (cmd.flagSuspicious()) {
            suspiciousNote = InputValidator.requireNonBlank(cmd.suspiciousReason(), "Suspicious flag reason", 500);
        }
        final String finalSuspiciousNote = suspiciousNote;

        return txManager.inTransaction(conn -> {
            if (!cmd.confirmDistinctDespiteMatch()) {
                List<EmergencyCase> dupes = caseDao.findRecentActiveByPhone(
                        conn, cleanCallerPhone, Instant.now().minus(2, ChronoUnit.HOURS));
                if (!dupes.isEmpty()) {
                    throw new BusinessRuleException(
                            "Possible duplicate active emergency found for phone " + cleanCallerPhone
                            + " (" + dupes.get(0).getCaseCode() + "). Review existing case or confirm distinct emergency.");
                }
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
            ec.setRequesterUserId(null); // App account is not required for telephone emergencies.
            ec.setOperatorUserId(operator.getUserId());
            ec.setSourceType(SourceType.PHONE);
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
            ec.setSuspiciousFlagged(cmd.flagSuspicious());
            ec.setSuspiciousFlagReason(finalSuspiciousNote);
            long caseId = caseDao.insert(conn, ec);

            CaseStatusHistory history = new CaseStatusHistory();
            history.setCaseId(caseId);
            history.setFromStatus(null);
            history.setToStatus(CaseStatus.SUBMITTED.name());
            history.setFromSeverity(null);
            history.setToSeverity(validSeverity);
            history.setChangedByUserId(operator.getUserId());
            history.setChangeNote("Registered via Telephone Hotline"
                    + (selectedHospital != null ? " (Caller Hospital: " + selectedHospital.getHospitalName() + ")" : "")
                    + (cmd.flagSuspicious() ? " [Flagged suspicious: " + finalSuspiciousNote + "]" : ""));
            caseHistoryDao.insert(conn, history);

            auditService.record(conn, operator.getUserId(),
                    cmd.flagSuspicious() ? "CREATE_PHONE_CASE_FLAGGED" : "CREATE_PHONE_CASE",
                    "EMERGENCY_CASE", caseId,
                    null, ec.getCaseCode(),
                    "Registered PHONE case in " + cmd.operationalZone().name());
            return caseDao.findById(conn, caseId).orElse(ec);
        });
    }
}
