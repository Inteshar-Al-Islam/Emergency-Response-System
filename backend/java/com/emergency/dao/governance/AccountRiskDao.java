package com.emergency.dao.governance;

import com.emergency.dao.common.DaoHelper;
import com.emergency.model.entity.AccountRisk;
import com.emergency.model.enums.ReviewStatus;
import com.emergency.model.enums.RiskLevel;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AccountRiskDao {

    private static final String BASE_SELECT = """
            SELECT ar.user_id, u.full_name AS user_full_name, u.phone AS user_phone,
                   ar.risk_level, ar.confirmed_misuse_count, ar.review_status,
                   ar.last_reviewed_by, rev.full_name AS reviewer_name,
                   ar.restriction_reason, ar.updated_at
            FROM account_risk ar
            JOIN users u ON u.user_id = ar.user_id
            LEFT JOIN users rev ON rev.user_id = ar.last_reviewed_by
            """;

    public Optional<AccountRisk> findByUserId(Connection conn, long userId) throws SQLException {
        String sql = BASE_SELECT + " WHERE ar.user_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public List<AccountRisk> findAllNonGreenOrPending(Connection conn) throws SQLException {
        String sql = BASE_SELECT + """
                WHERE ar.risk_level <> 'GREEN' OR ar.review_status <> 'NONE'
                ORDER BY FIELD(ar.risk_level, 'SUSPENDED', 'RED', 'YELLOW', 'GREEN'), ar.updated_at DESC
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<AccountRisk> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        }
    }

    public List<AccountRisk> findAllPublicRisks(Connection conn) throws SQLException {
        String sql = BASE_SELECT + """
                JOIN roles r ON r.role_id = u.role_id
                WHERE r.role_name = 'PUBLIC_USER'
                ORDER BY FIELD(ar.risk_level, 'SUSPENDED', 'RED', 'YELLOW', 'GREEN'), ar.updated_at DESC
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<AccountRisk> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        }
    }

    public void upsert(Connection conn, AccountRisk risk) throws SQLException {
        String sql = """
                INSERT INTO account_risk (
                    user_id, risk_level, confirmed_misuse_count, review_status,
                    last_reviewed_by, restriction_reason
                ) VALUES (?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                    risk_level = VALUES(risk_level),
                    confirmed_misuse_count = VALUES(confirmed_misuse_count),
                    review_status = VALUES(review_status),
                    last_reviewed_by = VALUES(last_reviewed_by),
                    restriction_reason = VALUES(restriction_reason)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, risk.getUserId());
            ps.setString(2, risk.getRiskLevel().name());
            ps.setInt(3, risk.getConfirmedMisuseCount());
            ps.setString(4, risk.getReviewStatus().name());
            DaoHelper.setNullableLong(ps, 5, risk.getLastReviewedBy());
            DaoHelper.setNullableString(ps, 6, risk.getRestrictionReason());
            ps.executeUpdate();
        }
    }

    private AccountRisk mapRow(ResultSet rs) throws SQLException {
        AccountRisk r = new AccountRisk();
        r.setUserId(rs.getLong("user_id"));
        r.setUserFullName(rs.getString("user_full_name"));
        r.setUserPhone(rs.getString("user_phone"));
        r.setRiskLevel(DaoHelper.getEnum(rs, "risk_level", RiskLevel.class));
        r.setConfirmedMisuseCount(rs.getInt("confirmed_misuse_count"));
        r.setReviewStatus(DaoHelper.getEnum(rs, "review_status", ReviewStatus.class));
        r.setLastReviewedBy(DaoHelper.getNullableLong(rs, "last_reviewed_by"));
        r.setLastReviewedByName(rs.getString("reviewer_name"));
        r.setRestrictionReason(rs.getString("restriction_reason"));
        r.setUpdatedAt(DaoHelper.getInstant(rs, "updated_at"));
        return r;
    }
}
