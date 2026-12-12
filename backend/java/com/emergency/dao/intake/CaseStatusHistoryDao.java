package com.emergency.dao.intake;

import com.emergency.dao.common.DaoHelper;
import com.emergency.model.entity.CaseStatusHistory;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class CaseStatusHistoryDao {

    public long insert(Connection conn, CaseStatusHistory entry) throws SQLException {
        String sql = """
                INSERT INTO case_status_history (
                    case_id, from_status, to_status, from_severity, to_severity,
                    changed_by_user_id, change_note
                ) VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, entry.getCaseId());
            DaoHelper.setNullableString(ps, 2, entry.getFromStatus());
            ps.setString(3, entry.getToStatus());
            DaoHelper.setNullableInt(ps, 4, entry.getFromSeverity());
            DaoHelper.setNullableInt(ps, 5, entry.getToSeverity());
            ps.setLong(6, entry.getChangedByUserId());
            DaoHelper.setNullableString(ps, 7, entry.getChangeNote());
            ps.executeUpdate();
            long id = DaoHelper.extractGeneratedId(ps);
            entry.setHistoryId(id);
            return id;
        }
    }

    public List<CaseStatusHistory> findByCaseId(Connection conn, long caseId) throws SQLException {
        String sql = """
                SELECT h.history_id, h.case_id, h.from_status, h.to_status,
                       h.from_severity, h.to_severity, h.changed_by_user_id,
                       u.full_name AS changed_by_name, h.change_note, h.changed_at
                FROM case_status_history h
                JOIN users u ON u.user_id = h.changed_by_user_id
                WHERE h.case_id = ?
                ORDER BY h.changed_at ASC, h.history_id ASC
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, caseId);
            try (ResultSet rs = ps.executeQuery()) {
                List<CaseStatusHistory> list = new ArrayList<>();
                while (rs.next()) {
                    CaseStatusHistory h = new CaseStatusHistory();
                    h.setHistoryId(rs.getLong("history_id"));
                    h.setCaseId(rs.getLong("case_id"));
                    h.setFromStatus(rs.getString("from_status"));
                    h.setToStatus(rs.getString("to_status"));
                    h.setFromSeverity(DaoHelper.getNullableInt(rs, "from_severity"));
                    h.setToSeverity(DaoHelper.getNullableInt(rs, "to_severity"));
                    h.setChangedByUserId(rs.getLong("changed_by_user_id"));
                    h.setChangedByName(rs.getString("changed_by_name"));
                    h.setChangeNote(rs.getString("change_note"));
                    h.setChangedAt(DaoHelper.getInstant(rs, "changed_at"));
                    list.add(h);
                }
                return list;
            }
        }
    }

    public List<CaseStatusHistory> findRecent(Connection conn, int limit) throws SQLException {
        String sql = """
                SELECT h.history_id, h.case_id, h.from_status, h.to_status,
                       h.from_severity, h.to_severity, h.changed_by_user_id,
                       u.full_name AS changed_by_name, h.change_note, h.changed_at
                FROM case_status_history h
                JOIN users u ON u.user_id = h.changed_by_user_id
                ORDER BY h.changed_at DESC, h.history_id DESC
                LIMIT ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                List<CaseStatusHistory> list = new ArrayList<>();
                while (rs.next()) {
                    CaseStatusHistory h = new CaseStatusHistory();
                    h.setHistoryId(rs.getLong("history_id"));
                    h.setCaseId(rs.getLong("case_id"));
                    h.setFromStatus(rs.getString("from_status"));
                    h.setToStatus(rs.getString("to_status"));
                    h.setFromSeverity(DaoHelper.getNullableInt(rs, "from_severity"));
                    h.setToSeverity(DaoHelper.getNullableInt(rs, "to_severity"));
                    h.setChangedByUserId(rs.getLong("changed_by_user_id"));
                    h.setChangedByName(rs.getString("changed_by_name"));
                    h.setChangeNote(rs.getString("change_note"));
                    h.setChangedAt(DaoHelper.getInstant(rs, "changed_at"));
                    list.add(h);
                }
                return list;
            }
        }
    }
}
