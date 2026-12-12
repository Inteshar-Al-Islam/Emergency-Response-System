package com.emergency.service.governance;

import com.emergency.config.TransactionManager;
import com.emergency.dao.governance.ReportDao;
import com.emergency.model.entity.ReportSummary;
import com.emergency.model.enums.RoleType;
import com.emergency.security.AuthorizationGuard;
import com.emergency.security.SessionContext;

/**
 * Aggregated operational summary reporting omitting unnecessary patient PII.
 */
public class ReportService {

    private final TransactionManager txManager;
    private final ReportDao reportDao;
    private final SessionContext sessionContext;

    public ReportService(TransactionManager txManager, ReportDao reportDao, SessionContext sessionContext) {
        this.txManager = txManager;
        this.reportDao = reportDao;
        this.sessionContext = sessionContext;
    }

    public ReportSummary getOperationalSummary() {
        AuthorizationGuard.requireRole(sessionContext, RoleType.ADMIN, RoleType.DISPATCHER);
        return txManager.inReadOnly(reportDao::fetchSummary);
    }
}
