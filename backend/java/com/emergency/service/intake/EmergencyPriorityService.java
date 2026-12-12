package com.emergency.service.intake;

import com.emergency.config.TransactionManager;
import com.emergency.dao.intake.CaseStatusHistoryDao;
import com.emergency.dao.intake.EmergencyCaseDao;
import com.emergency.exception.BusinessRuleException;
import com.emergency.exception.NotFoundException;
import com.emergency.model.entity.CaseStatusHistory;
import com.emergency.model.entity.EmergencyCase;
import com.emergency.model.entity.User;
import com.emergency.model.enums.CaseStatus;
import com.emergency.model.enums.RoleType;
import com.emergency.security.AuthorizationGuard;
import com.emergency.security.SessionContext;
import com.emergency.service.governance.AuditService;
import com.emergency.validation.InputValidator;
import java.util.List;

/**
 * Shared emergency queue querying and human-controlled operational severity adjustments.
 */
public class EmergencyPriorityService {

    private final TransactionManager txManager;
    private final EmergencyCaseDao caseDao;
    private final CaseStatusHistoryDao caseHistoryDao;
    private final AuditService auditService;
    private final SessionContext sessionContext;

    public EmergencyPriorityService(
            TransactionManager txManager,
            EmergencyCaseDao caseDao,
            CaseStatusHistoryDao caseHistoryDao,
            AuditService auditService,
            SessionContext sessionContext) {
        this.txManager = txManager;
        this.caseDao = caseDao;
        this.caseHistoryDao = caseHistoryDao;
        this.auditService = auditService;
        this.sessionContext = sessionContext;
    }

    public List<EmergencyCase> getPrioritizedPendingQueue() {
        AuthorizationGuard.requireRole(sessionContext,
                RoleType.DISPATCHER, RoleType.CALL_OPERATOR, RoleType.ADMIN);
        List<EmergencyCase> pending = txManager.inReadOnly(caseDao::findQueueOrdered);
        return EmergencyPriorityComparator.orderWithPriorityQueue(pending);
    }

    public List<EmergencyCase> getAllActiveCases() {
        AuthorizationGuard.requireRole(sessionContext,
                RoleType.DISPATCHER, RoleType.CALL_OPERATOR, RoleType.ADMIN);
        List<EmergencyCase> active = txManager.inReadOnly(caseDao::findActiveOrdered);
        return EmergencyPriorityComparator.orderWithPriorityQueue(active);
    }

    public List<EmergencyCase> getAllCases() {
        AuthorizationGuard.requireRole(sessionContext,
                RoleType.DISPATCHER, RoleType.CALL_OPERATOR, RoleType.ADMIN);
        return txManager.inReadOnly(caseDao::findAllOrdered);
    }

    public void adjustOperationalSeverity(long caseId, int newSeverity, String rationale) {
        User dispatcher = AuthorizationGuard.requireRole(sessionContext, RoleType.DISPATCHER);
        int validSeverity = InputValidator.requireSeverity(newSeverity);
        String cleanRationale = InputValidator.requireNonBlank(rationale, "Priority change rationale", 500);

        txManager.inTransactionVoid(conn -> {
            EmergencyCase ec = caseDao.findByIdForUpdate(conn, caseId)
                    .orElseThrow(() -> new NotFoundException("Emergency case not found."));
            if (ec.getCaseStatus().isTerminal()) {
                throw new BusinessRuleException("Cannot adjust priority of a completed or cancelled case.");
            }

            int previousSeverity = ec.getSeverityLevel();
            CaseStatus previousStatus = ec.getCaseStatus();
            CaseStatus nextStatus = previousStatus == CaseStatus.SUBMITTED ? CaseStatus.UNDER_REVIEW : previousStatus;

            caseDao.updateSeverity(conn, caseId, validSeverity);
            if (nextStatus != previousStatus) {
                caseDao.updateStatus(conn, caseId, nextStatus, null);
            }

            CaseStatusHistory history = new CaseStatusHistory();
            history.setCaseId(caseId);
            history.setFromStatus(previousStatus.name());
            history.setToStatus(nextStatus.name());
            history.setFromSeverity(previousSeverity);
            history.setToSeverity(validSeverity);
            history.setChangedByUserId(dispatcher.getUserId());
            history.setChangeNote("Severity confirmed/adjusted: " + cleanRationale);
            caseHistoryDao.insert(conn, history);

            auditService.record(conn, dispatcher.getUserId(), "ADJUST_SEVERITY", "EMERGENCY_CASE", caseId,
                    "severity=" + previousSeverity, "severity=" + validSeverity, cleanRationale);
        });
    }
}
