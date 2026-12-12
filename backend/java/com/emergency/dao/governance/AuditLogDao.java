package com.emergency.dao.governance;

import com.emergency.dao.common.DaoHelper;
import com.emergency.model.entity.AuditLog;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class AuditLogDao {

    public long insert(Connection conn, AuditLog log) throws SQLException {
        String sql = """
                INSERT INTO audit_logs (
                    actor_user_id, action_type, entity_type, entity_id,
                    old_value, new_value, details
                ) VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            DaoHelper.setNullableLong(ps, 1, log.getActorUserId());
            ps.setString(2, log.getActionType());
            ps.setString(3, log.getEntityType());
            DaoHelper.setNullableLong(ps, 4, log.getEntityId());
            DaoHelper.setNullableString(ps, 5, log.getOldValue());
            DaoHelper.setNullableString(ps, 6, log.getNewValue());
            DaoHelper.setNullableString(ps, 7, log.getDetails());
            ps.executeUpdate();
            long id = DaoHelper.extractGeneratedId(ps);
            log.setAuditId(id);
            return id;
        }
    }

    public List<AuditLog> findRecent(Connection conn, int limit) throws SQLException {
        String sql = """
                SELECT a.audit_id, a.actor_user_id, u.full_name AS actor_name,
                       a.action_type, a.entity_type, a.entity_id,
                       a.old_value, a.new_value, a.details, a.created_at
                FROM audit_logs a
                LEFT JOIN users u ON u.user_id = a.actor_user_id
                ORDER BY a.created_at DESC, a.audit_id DESC
                LIMIT ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                List<AuditLog> list = new ArrayList<>();
                while (rs.next()) {
                    AuditLog log = new AuditLog();
                    log.setAuditId(rs.getLong("audit_id"));
                    log.setActorUserId(DaoHelper.getNullableLong(rs, "actor_user_id"));
                    log.setActorName(rs.getString("actor_name"));
                    log.setActionType(rs.getString("action_type"));
                    log.setEntityType(rs.getString("entity_type"));
                    log.setEntityId(DaoHelper.getNullableLong(rs, "entity_id"));
                    log.setOldValue(rs.getString("old_value"));
                    log.setNewValue(rs.getString("new_value"));
                    log.setDetails(rs.getString("details"));
                    log.setCreatedAt(DaoHelper.getInstant(rs, "created_at"));
                    list.add(log);
                }
                return list;
            }
        }
    }
}
