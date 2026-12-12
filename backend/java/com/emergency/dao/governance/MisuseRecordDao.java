package com.emergency.dao.governance;

import com.emergency.dao.common.DaoHelper;
import com.emergency.model.entity.MisuseRecord;
import com.emergency.model.enums.MisuseDecision;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MisuseRecordDao {

    private static final String BASE_SELECT = """
            SELECT m.misuse_id, m.user_id, u.full_name AS user_full_name,
                   m.case_id, ec.case_code,
                   m.reported_by_user_id, rep.full_name AS reported_by_name,
                   m.reason, m.evidence_notes,
                   m.reviewed_by, rev.full_name AS reviewed_by_name,
                   m.decision, m.review_date, m.created_at
            FROM misuse_records m
            JOIN users u ON u.user_id = m.user_id
            LEFT JOIN emergency_cases ec ON ec.case_id = m.case_id
            LEFT JOIN users rep ON rep.user_id = m.reported_by_user_id
            LEFT JOIN users rev ON rev.user_id = m.reviewed_by
            """;

    public Optional<MisuseRecord> findById(Connection conn, long misuseId) throws SQLException {
        String sql = BASE_SELECT + " WHERE m.misuse_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, misuseId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public List<MisuseRecord> findByUserId(Connection conn, long userId) throws SQLException {
        String sql = BASE_SELECT + " WHERE m.user_id = ? ORDER BY m.created_at DESC, m.misuse_id DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                List<MisuseRecord> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
                return list;
            }
        }
    }

    public List<MisuseRecord> findAll(Connection conn) throws SQLException {
        String sql = BASE_SELECT + " ORDER BY m.created_at DESC, m.misuse_id DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<MisuseRecord> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        }
    }

    public int countConfirmedMisuseSince(Connection conn, long userId, Instant since) throws SQLException {
        String sql = """
                SELECT COUNT(*) FROM misuse_records
                WHERE user_id = ?
                  AND decision IN ('CONFIRMED_MISUSE', 'SUSPEND_APP')
                  AND COALESCE(review_date, created_at) >= ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setTimestamp(2, Timestamp.from(since));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public long insert(Connection conn, MisuseRecord record) throws SQLException {
        String sql = """
                INSERT INTO misuse_records (
                    user_id, case_id, reported_by_user_id, reason, evidence_notes,
                    reviewed_by, decision, review_date
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, record.getUserId());
            DaoHelper.setNullableLong(ps, 2, record.getCaseId());
            DaoHelper.setNullableLong(ps, 3, record.getReportedByUserId());
            ps.setString(4, record.getReason());
            ps.setString(5, record.getEvidenceNotes());
            DaoHelper.setNullableLong(ps, 6, record.getReviewedBy());
            ps.setString(7, record.getDecision().name());
            DaoHelper.setNullableTimestamp(ps, 8, record.getReviewDate());
            ps.executeUpdate();
            long id = DaoHelper.extractGeneratedId(ps);
            record.setMisuseId(id);
            return id;
        }
    }

    public void updateReview(
            Connection conn,
            long misuseId,
            long reviewerId,
            MisuseDecision decision,
            String updatedNotes,
            Instant reviewDate) throws SQLException {
        String sql = """
                UPDATE misuse_records
                SET reviewed_by = ?, decision = ?, evidence_notes = ?, review_date = ?
                WHERE misuse_id = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, reviewerId);
            ps.setString(2, decision.name());
            ps.setString(3, updatedNotes);
            ps.setTimestamp(4, Timestamp.from(reviewDate));
            ps.setLong(5, misuseId);
            ps.executeUpdate();
        }
    }

    private MisuseRecord mapRow(ResultSet rs) throws SQLException {
        MisuseRecord m = new MisuseRecord();
        m.setMisuseId(rs.getLong("misuse_id"));
        m.setUserId(rs.getLong("user_id"));
        m.setUserFullName(rs.getString("user_full_name"));
        m.setCaseId(DaoHelper.getNullableLong(rs, "case_id"));
        m.setCaseCode(rs.getString("case_code"));
        m.setReportedByUserId(DaoHelper.getNullableLong(rs, "reported_by_user_id"));
        m.setReportedByName(rs.getString("reported_by_name"));
        m.setReason(rs.getString("reason"));
        m.setEvidenceNotes(rs.getString("evidence_notes"));
        m.setReviewedBy(DaoHelper.getNullableLong(rs, "reviewed_by"));
        m.setReviewedByName(rs.getString("reviewed_by_name"));
        m.setDecision(DaoHelper.getEnum(rs, "decision", MisuseDecision.class));
        m.setReviewDate(DaoHelper.getInstant(rs, "review_date"));
        m.setCreatedAt(DaoHelper.getInstant(rs, "created_at"));
        return m;
    }
}
