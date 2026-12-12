package com.emergency.dao.dispatch;

import com.emergency.dao.common.DaoHelper;
import com.emergency.model.entity.AssignmentStatusHistory;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class AssignmentStatusHistoryDao {

    public long insert(Connection conn, AssignmentStatusHistory entry) throws SQLException {
        String sql = """
                INSERT INTO assignment_status_history (
                    assignment_id, from_status, to_status, changed_by_user_id, notes
                ) VALUES (?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, entry.getAssignmentId());
            DaoHelper.setNullableString(ps, 2, entry.getFromStatus());
            ps.setString(3, entry.getToStatus());
            ps.setLong(4, entry.getChangedByUserId());
            DaoHelper.setNullableString(ps, 5, entry.getNotes());
            ps.executeUpdate();
            long id = DaoHelper.extractGeneratedId(ps);
            entry.setHistoryId(id);
            return id;
        }
    }

    public List<AssignmentStatusHistory> findByAssignmentId(Connection conn, long assignmentId) throws SQLException {
        String sql = """
                SELECT h.history_id, h.assignment_id, h.from_status, h.to_status,
                       h.changed_by_user_id, u.full_name AS changed_by_name, h.notes, h.changed_at
                FROM assignment_status_history h
                JOIN users u ON u.user_id = h.changed_by_user_id
                WHERE h.assignment_id = ?
                ORDER BY h.changed_at ASC, h.history_id ASC
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, assignmentId);
            try (ResultSet rs = ps.executeQuery()) {
                List<AssignmentStatusHistory> list = new ArrayList<>();
                while (rs.next()) {
                    AssignmentStatusHistory h = new AssignmentStatusHistory();
                    h.setHistoryId(rs.getLong("history_id"));
                    h.setAssignmentId(rs.getLong("assignment_id"));
                    h.setFromStatus(rs.getString("from_status"));
                    h.setToStatus(rs.getString("to_status"));
                    h.setChangedByUserId(rs.getLong("changed_by_user_id"));
                    h.setChangedByName(rs.getString("changed_by_name"));
                    h.setNotes(rs.getString("notes"));
                    h.setChangedAt(DaoHelper.getInstant(rs, "changed_at"));
                    list.add(h);
                }
                return list;
            }
        }
    }
}
