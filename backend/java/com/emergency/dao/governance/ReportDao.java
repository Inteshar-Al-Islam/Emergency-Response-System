package com.emergency.dao.governance;

import com.emergency.dao.common.DaoHelper;
import com.emergency.model.entity.ReportSummary;
import com.emergency.model.enums.CaseStatus;
import com.emergency.model.enums.EmergencyCategory;
import com.emergency.model.enums.OperationalZone;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Aggregated operational report queries omitting patient PII.
 */
public class ReportDao {

    public ReportSummary fetchSummary(Connection conn) throws SQLException {
        ReportSummary summary = new ReportSummary();

        String caseStatsSql = """
                SELECT COUNT(*) AS total_cases,
                       SUM(CASE WHEN case_status NOT IN ('COMPLETED', 'CANCELLED') THEN 1 ELSE 0 END) AS active_cases,
                       SUM(CASE WHEN case_status = 'COMPLETED' THEN 1 ELSE 0 END) AS completed_cases,
                       SUM(CASE WHEN case_status = 'CANCELLED' THEN 1 ELSE 0 END) AS cancelled_cases,
                       SUM(CASE WHEN case_status = 'UNAVAILABLE' THEN 1 ELSE 0 END) AS unavailable_cases,
                       SUM(CASE WHEN case_status IN ('SUBMITTED', 'UNDER_REVIEW', 'UNAVAILABLE') THEN 1 ELSE 0 END) AS awaiting_cases,
                       SUM(CASE WHEN case_status = 'COMPLETED' AND DATE(updated_at) = CURRENT_DATE() THEN 1 ELSE 0 END) AS resolved_today,
                       SUM(CASE WHEN source_type = 'APP' THEN 1 ELSE 0 END) AS app_cases,
                       SUM(CASE WHEN source_type = 'PHONE' THEN 1 ELSE 0 END) AS phone_cases
                FROM emergency_cases
                """;
        try (PreparedStatement ps = conn.prepareStatement(caseStatsSql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                summary.setTotalCases(rs.getInt("total_cases"));
                summary.setActiveCases(rs.getInt("active_cases"));
                summary.setCompletedCases(rs.getInt("completed_cases"));
                summary.setCancelledCases(rs.getInt("cancelled_cases"));
                summary.setUnavailableCases(rs.getInt("unavailable_cases"));
                summary.setAwaitingDispatchCases(rs.getInt("awaiting_cases"));
                summary.setResolvedTodayCases(rs.getInt("resolved_today"));
                summary.setAppCases(rs.getInt("app_cases"));
                summary.setPhoneCases(rs.getInt("phone_cases"));
            }
        }

        String fleetSql = """
                SELECT COUNT(*) AS total_active,
                       SUM(CASE WHEN operational_status = 'AVAILABLE' THEN 1 ELSE 0 END) AS available_count,
                       SUM(CASE WHEN operational_status IN ('ASSIGNED','EN_ROUTE','AT_SCENE','TRANSPORTING_PATIENT') THEN 1 ELSE 0 END) AS dispatched_count,
                       SUM(CASE WHEN operational_status = 'OUT_OF_SERVICE' THEN 1 ELSE 0 END) AS oos_count
                FROM ambulances
                WHERE active_status = TRUE
                """;
        try (PreparedStatement ps = conn.prepareStatement(fleetSql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                summary.setTotalActiveAmbulances(rs.getInt("total_active"));
                summary.setAvailableAmbulances(rs.getInt("available_count"));
                summary.setDispatchedAmbulances(rs.getInt("dispatched_count"));
                summary.setOutOfServiceAmbulances(rs.getInt("oos_count"));
            }
        }

        String riskSql = """
                SELECT SUM(CASE WHEN risk_level IN ('YELLOW', 'RED') THEN 1 ELSE 0 END) AS flagged_red,
                       SUM(CASE WHEN risk_level = 'SUSPENDED' THEN 1 ELSE 0 END) AS suspended,
                       SUM(CASE WHEN review_status IN ('PENDING_REVIEW', 'UNDER_INVESTIGATION') THEN 1 ELSE 0 END) AS review_queue
                FROM account_risk
                """;
        try (PreparedStatement ps = conn.prepareStatement(riskSql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                summary.setFlaggedOrRedAccounts(rs.getInt("flagged_red"));
                summary.setSuspendedAccounts(rs.getInt("suspended"));
                summary.setReviewQueueAccounts(rs.getInt("review_queue"));
            }
        }

        String usersSql = """
                SELECT COUNT(*) AS total_users,
                       SUM(CASE WHEN account_status = 'ACTIVE' THEN 1 ELSE 0 END) AS active_users,
                       SUM(CASE WHEN account_status = 'SUSPENDED' THEN 1 ELSE 0 END) AS suspended_users
                FROM users
                """;
        try (PreparedStatement ps = conn.prepareStatement(usersSql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                summary.setTotalUsers(rs.getInt("total_users"));
                summary.setActiveUsers(rs.getInt("active_users"));
                summary.setSuspendedUsers(rs.getInt("suspended_users"));
            }
        }

        Map<OperationalZone, Integer> byZone = new EnumMap<>(OperationalZone.class);
        for (OperationalZone z : OperationalZone.values()) {
            byZone.put(z, 0);
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT operational_zone, COUNT(*) AS cnt FROM emergency_cases GROUP BY operational_zone");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                OperationalZone z = DaoHelper.getEnum(rs, "operational_zone", OperationalZone.class);
                byZone.put(z, rs.getInt("cnt"));
            }
        }
        summary.setCasesByZone(byZone);

        Map<Integer, Integer> bySeverity = new LinkedHashMap<>();
        for (int s = 5; s >= 1; s--) {
            bySeverity.put(s, 0);
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT severity_level, COUNT(*) AS cnt FROM emergency_cases GROUP BY severity_level");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                bySeverity.put(rs.getInt("severity_level"), rs.getInt("cnt"));
            }
        }
        summary.setCasesBySeverity(bySeverity);

        Map<EmergencyCategory, Integer> byCategory = new EnumMap<>(EmergencyCategory.class);
        for (EmergencyCategory cat : EmergencyCategory.values()) {
            byCategory.put(cat, 0);
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT emergency_category, COUNT(*) AS cnt FROM emergency_cases GROUP BY emergency_category");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                EmergencyCategory cat = DaoHelper.getEnum(rs, "emergency_category", EmergencyCategory.class);
                byCategory.put(cat, rs.getInt("cnt"));
            }
        }
        summary.setCasesByCategory(byCategory);

        Map<CaseStatus, Integer> byStatus = new EnumMap<>(CaseStatus.class);
        for (CaseStatus st : CaseStatus.values()) {
            byStatus.put(st, 0);
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT case_status, COUNT(*) AS cnt FROM emergency_cases GROUP BY case_status");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                CaseStatus st = DaoHelper.getEnum(rs, "case_status", CaseStatus.class);
                byStatus.put(st, rs.getInt("cnt"));
            }
        }
        summary.setCasesByStatus(byStatus);

        Map<String, Integer> dailyTotal = new LinkedHashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT DATE(created_at) AS day_key, COUNT(*) AS cnt FROM emergency_cases "
                + "GROUP BY DATE(created_at) ORDER BY day_key ASC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                dailyTotal.put(rs.getString("day_key"), rs.getInt("cnt"));
            }
        }
        summary.setDailyCaseVolume(dailyTotal);

        Map<String, Integer> dailyCompleted = new LinkedHashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT DATE(updated_at) AS day_key, COUNT(*) AS cnt FROM emergency_cases "
                + "WHERE case_status = 'COMPLETED' GROUP BY DATE(updated_at) ORDER BY day_key ASC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                dailyCompleted.put(rs.getString("day_key"), rs.getInt("cnt"));
            }
        }
        summary.setDailyCompletedVolume(dailyCompleted);

        return summary;
    }
}
