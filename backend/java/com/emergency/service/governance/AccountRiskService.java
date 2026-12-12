package com.emergency.service.governance;

import com.emergency.config.TransactionManager;
import com.emergency.dao.auth.UserDao;
import com.emergency.dao.governance.AccountRiskDao;
import com.emergency.dao.governance.MisuseRecordDao;
import com.emergency.dao.intake.EmergencyCaseDao;
import com.emergency.exception.BusinessRuleException;
import com.emergency.exception.NotFoundException;
import com.emergency.model.entity.AccountRisk;
import com.emergency.model.entity.EmergencyCase;
import com.emergency.model.entity.MisuseRecord;
import com.emergency.model.entity.User;
import com.emergency.model.enums.AccountStatus;
import com.emergency.model.enums.MisuseDecision;
import com.emergency.model.enums.ReviewStatus;
import com.emergency.model.enums.RiskLevel;
import com.emergency.model.enums.RoleType;
import com.emergency.security.AuthorizationGuard;
import com.emergency.security.SessionContext;
import com.emergency.validation.InputValidator;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

/**
 * Account risk monitoring, admin misuse investigation, and app-privilege suspension/reactivation.
 * Safety invariant: a YELLOW or RED risk state NEVER blocks or rejects a current emergency request.
 */
public class AccountRiskService {

    public static final int RED_FLAG_THRESHOLD_30_DAYS = 3;

    private final TransactionManager txManager;
    private final AccountRiskDao accountRiskDao;
    private final MisuseRecordDao misuseRecordDao;
    private final EmergencyCaseDao caseDao;
    private final UserDao userDao;
    private final AuditService auditService;
    private final SessionContext sessionContext;

    public AccountRiskService(
            TransactionManager txManager,
            AccountRiskDao accountRiskDao,
            MisuseRecordDao misuseRecordDao,
            EmergencyCaseDao caseDao,
            UserDao userDao,
            AuditService auditService,
            SessionContext sessionContext) {
        this.txManager = txManager;
        this.accountRiskDao = accountRiskDao;
        this.misuseRecordDao = misuseRecordDao;
        this.caseDao = caseDao;
        this.userDao = userDao;
        this.auditService = auditService;
        this.sessionContext = sessionContext;
    }

    public Optional<AccountRisk> getMyRiskStatus() {
        User user = AuthorizationGuard.requireRole(sessionContext, RoleType.PUBLIC_USER);
        return txManager.inReadOnly(conn -> accountRiskDao.findByUserId(conn, user.getUserId()));
    }

    public List<AccountRisk> listMonitoredAccounts() {
        AuthorizationGuard.requireRole(sessionContext, RoleType.ADMIN, RoleType.DISPATCHER);
        return txManager.inReadOnly(accountRiskDao::findAllNonGreenOrPending);
    }

    public List<AccountRisk> listAllPublicUserRisks() {
        AuthorizationGuard.requireRole(sessionContext, RoleType.ADMIN);
        return txManager.inReadOnly(accountRiskDao::findAllPublicRisks);
    }

    public List<MisuseRecord> listMisuseRecords(Long filterUserId) {
        AuthorizationGuard.requireRole(sessionContext, RoleType.ADMIN);
        return txManager.inReadOnly(conn -> filterUserId == null
                ? misuseRecordDao.findAll(conn)
                : misuseRecordDao.findByUserId(conn, filterUserId));
    }

    public void flagSuspiciousCase(long caseId, String reason) {
        User staff = AuthorizationGuard.requireRole(sessionContext, RoleType.CALL_OPERATOR, RoleType.DISPATCHER);
        String cleanReason = InputValidator.requireNonBlank(reason, "Suspicious flag reason", 500);

        txManager.inTransactionVoid(conn -> {
            EmergencyCase ec = caseDao.findByIdForUpdate(conn, caseId)
                    .orElseThrow(() -> new NotFoundException("Emergency case not found."));

            caseDao.markSuspicious(conn, caseId, cleanReason);

            if (ec.getRequesterUserId() != null) {
                long requesterId = ec.getRequesterUserId();
                AccountRisk risk = accountRiskDao.findByUserId(conn, requesterId)
                        .orElseGet(() -> defaultRisk(requesterId));
                RiskLevel prevLevel = risk.getRiskLevel();
                if (risk.getRiskLevel() == RiskLevel.GREEN) {
                    risk.setRiskLevel(RiskLevel.YELLOW);
                }
                risk.setReviewStatus(ReviewStatus.PENDING_REVIEW);
                risk.setRestrictionReason(cleanReason);
                accountRiskDao.upsert(conn, risk);

                MisuseRecord mr = new MisuseRecord();
                mr.setUserId(requesterId);
                mr.setCaseId(caseId);
                mr.setReportedByUserId(staff.getUserId());
                mr.setReason("Suspicious emergency request flagged");
                mr.setEvidenceNotes(cleanReason);
                mr.setDecision(MisuseDecision.PENDING);
                misuseRecordDao.insert(conn, mr);

                auditService.record(conn, staff.getUserId(), "FLAG_SUSPICIOUS_ACCOUNT", "USER", requesterId,
                        prevLevel.name(), risk.getRiskLevel().name(), cleanReason);
            } else {
                auditService.record(conn, staff.getUserId(), "FLAG_SUSPICIOUS_CASE", "EMERGENCY_CASE", caseId,
                        null, "SUSPICIOUS", cleanReason);
            }
        });
    }

    public MisuseRecord recordInvestigationDecision(
            long targetUserId,
            Long caseId,
            Long existingMisuseId,
            MisuseDecision decision,
            String reason,
            String evidenceNotes) {
        User admin = AuthorizationGuard.requireRole(sessionContext, RoleType.ADMIN);
        InputValidator.requireNonNull(decision, "Investigation decision");
        if (decision == MisuseDecision.PENDING) {
            throw new BusinessRuleException("Select a concluding investigation decision.");
        }
        String cleanReason = InputValidator.requireNonBlank(reason, "Reason", 255);
        String cleanEvidence = InputValidator.requireNonBlank(evidenceNotes, "Evidence notes", 2000);

        return txManager.inTransaction(conn -> {
            User targetUser = userDao.findById(conn, targetUserId)
                    .orElseThrow(() -> new NotFoundException("Target user not found."));
            if (targetUser.getRoleType() != RoleType.PUBLIC_USER) {
                throw new BusinessRuleException("Misuse risk investigation applies only to Public User accounts.");
            }

            Instant now = Instant.now();
            long misuseId;
            if (existingMisuseId != null) {
                MisuseRecord existing = misuseRecordDao.findById(conn, existingMisuseId)
                        .orElseThrow(() -> new NotFoundException("Misuse record not found."));
                if (existing.getUserId() != targetUserId) {
                    throw new BusinessRuleException("Misuse record does not belong to the selected user.");
                }
                misuseRecordDao.updateReview(conn, existingMisuseId, admin.getUserId(), decision, cleanEvidence, now);
                misuseId = existingMisuseId;
            } else {
                MisuseRecord mr = new MisuseRecord();
                mr.setUserId(targetUserId);
                mr.setCaseId(caseId);
                mr.setReportedByUserId(admin.getUserId());
                mr.setReason(cleanReason);
                mr.setEvidenceNotes(cleanEvidence);
                mr.setReviewedBy(admin.getUserId());
                mr.setDecision(decision);
                mr.setReviewDate(now);
                misuseId = misuseRecordDao.insert(conn, mr);
            }

            int confirmedLast30Days = misuseRecordDao.countConfirmedMisuseSince(
                    conn, targetUserId, now.minus(30, ChronoUnit.DAYS));

            AccountRisk risk = accountRiskDao.findByUserId(conn, targetUserId)
                    .orElseGet(() -> defaultRisk(targetUserId));
            RiskLevel prevRisk = risk.getRiskLevel();

            risk.setConfirmedMisuseCount(confirmedLast30Days);
            risk.setLastReviewedBy(admin.getUserId());

            if (decision == MisuseDecision.SUSPEND_APP) {
                risk.setRiskLevel(RiskLevel.SUSPENDED);
                risk.setReviewStatus(ReviewStatus.RESOLVED);
                risk.setRestrictionReason(cleanEvidence);
                userDao.updateAccountStatus(conn, targetUserId, AccountStatus.SUSPENDED);
            } else if (decision == MisuseDecision.CONFIRMED_MISUSE) {
                if (risk.getRiskLevel() != RiskLevel.SUSPENDED) {
                    risk.setRiskLevel(confirmedLast30Days >= RED_FLAG_THRESHOLD_30_DAYS
                            ? RiskLevel.RED
                            : RiskLevel.YELLOW);
                }
                risk.setReviewStatus(ReviewStatus.RESOLVED);
                risk.setRestrictionReason(cleanEvidence);
            } else {
                // UNCONFIRMED or CLEARED
                if (risk.getRiskLevel() != RiskLevel.SUSPENDED) {
                    risk.setRiskLevel(confirmedLast30Days >= RED_FLAG_THRESHOLD_30_DAYS
                            ? RiskLevel.RED
                            : RiskLevel.GREEN);
                }
                risk.setReviewStatus(ReviewStatus.RESOLVED);
                if (risk.getRiskLevel() == RiskLevel.GREEN) {
                    risk.setRestrictionReason(null);
                }
            }
            accountRiskDao.upsert(conn, risk);

            auditService.record(conn, admin.getUserId(), "RISK_INVESTIGATION_DECISION", "USER", targetUserId,
                    prevRisk.name(), risk.getRiskLevel().name(),
                    decision.name() + " (30d confirmed=" + confirmedLast30Days + "): " + cleanEvidence);

            return misuseRecordDao.findById(conn, misuseId).orElseThrow();
        });
    }

    public void reactivateAppPrivileges(long targetUserId, String reason) {
        User admin = AuthorizationGuard.requireRole(sessionContext, RoleType.ADMIN);
        String cleanReason = InputValidator.requireNonBlank(reason, "Reactivation reason", 500);

        txManager.inTransactionVoid(conn -> {
            User targetUser = userDao.findById(conn, targetUserId)
                    .orElseThrow(() -> new NotFoundException("User not found."));
            if (targetUser.getRoleType() != RoleType.PUBLIC_USER) {
                throw new BusinessRuleException("App privilege reactivation applies only to Public User accounts.");
            }

            AccountRisk risk = accountRiskDao.findByUserId(conn, targetUserId)
                    .orElseGet(() -> defaultRisk(targetUserId));
            RiskLevel prevLevel = risk.getRiskLevel();

            int confirmedLast30Days = misuseRecordDao.countConfirmedMisuseSince(
                    conn, targetUserId, Instant.now().minus(30, ChronoUnit.DAYS));

            RiskLevel restoredLevel = confirmedLast30Days >= RED_FLAG_THRESHOLD_30_DAYS
                    ? RiskLevel.RED
                    : RiskLevel.GREEN;

            userDao.updateAccountStatus(conn, targetUserId, AccountStatus.ACTIVE);
            risk.setRiskLevel(restoredLevel);
            risk.setConfirmedMisuseCount(confirmedLast30Days);
            risk.setReviewStatus(ReviewStatus.RESOLVED);
            risk.setLastReviewedBy(admin.getUserId());
            risk.setRestrictionReason(restoredLevel == RiskLevel.RED
                    ? "App privileges reactivated; Red warning retained from recent confirmed incidents."
                    : null);
            accountRiskDao.upsert(conn, risk);

            auditService.record(conn, admin.getUserId(), "REACTIVATE_APP_PRIVILEGES", "USER", targetUserId,
                    prevLevel.name(), restoredLevel.name(), cleanReason);
        });
    }

    private AccountRisk defaultRisk(long userId) {
        AccountRisk risk = new AccountRisk();
        risk.setUserId(userId);
        risk.setRiskLevel(RiskLevel.GREEN);
        risk.setConfirmedMisuseCount(0);
        risk.setReviewStatus(ReviewStatus.NONE);
        return risk;
    }
}
