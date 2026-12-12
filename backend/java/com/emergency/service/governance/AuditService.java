package com.emergency.service.governance;

import com.emergency.config.TransactionManager;
import com.emergency.dao.governance.AuditLogDao;
import com.emergency.model.entity.AuditLog;
import com.emergency.model.enums.RoleType;
import com.emergency.security.AuthorizationGuard;
import com.emergency.security.SessionContext;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * Centralized immutable operational and administrative audit service.
 */
public class AuditService {

    private final TransactionManager txManager;
    private final AuditLogDao auditLogDao;
    private final SessionContext sessionContext;

    public AuditService(TransactionManager txManager, AuditLogDao auditLogDao, SessionContext sessionContext) {
        this.txManager = txManager;
        this.auditLogDao = auditLogDao;
        this.sessionContext = sessionContext;
    }

    public void record(
            Connection conn,
            Long actorUserId,
            String actionType,
            String entityType,
            Long entityId,
            String oldValue,
            String newValue,
            String details) throws SQLException {
        AuditLog log = new AuditLog();
        log.setActorUserId(actorUserId);
        log.setActionType(truncate(actionType, 60));
        log.setEntityType(truncate(entityType, 60));
        log.setEntityId(entityId);
        log.setOldValue(truncate(oldValue, 1000));
        log.setNewValue(truncate(newValue, 1000));
        log.setDetails(truncate(details, 1000));
        auditLogDao.insert(conn, log);
    }

    public List<AuditLog> getRecentLogs(int limit) {
        AuthorizationGuard.requireRole(sessionContext, RoleType.ADMIN);
        int bounded = Math.max(1, Math.min(limit, 500));
        return txManager.inReadOnly(conn -> auditLogDao.findRecent(conn, bounded));
    }

    private String truncate(String val, int maxLen) {
        if (val == null) {
            return null;
        }
        return val.length() <= maxLen ? val : val.substring(0, maxLen);
    }
}
