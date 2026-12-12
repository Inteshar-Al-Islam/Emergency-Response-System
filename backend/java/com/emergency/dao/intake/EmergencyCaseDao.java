package com.emergency.dao.intake;

import com.emergency.dao.common.DaoHelper;
import com.emergency.model.entity.EmergencyCase;
import com.emergency.model.enums.CaseStatus;
import com.emergency.model.enums.EmergencyCategory;
import com.emergency.model.enums.OperationalZone;
import com.emergency.model.enums.RiskLevel;
import com.emergency.model.enums.SourceType;
import com.emergency.util.CaseCodeGenerator;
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
import java.util.UUID;

public class EmergencyCaseDao {

    private static final String BASE_SELECT = """
            SELECT ec.case_id, ec.case_code, ec.requester_user_id, ec.operator_user_id,
                   ec.source_type, ec.caller_name, ec.caller_phone, ec.patient_name,
                   ec.patient_age, ec.requested_for_other, ec.emergency_category,
                   ec.condition_description, ec.severity_level, ec.operational_zone,
                   ec.location, ec.landmark, ec.nearest_node_id,
                   nn.node_name AS nearest_node_name,
                   ec.case_status, ec.destination_hospital_id,
                   h.hospital_name AS destination_hospital_name,
                   ec.suspicious_flagged, ec.suspicious_flag_reason, ec.cancellation_reason,
                   ar.risk_level AS requester_risk_level,
                   amb.registration_number AS assigned_ambulance_reg,
                   ec.created_at, ec.updated_at
            FROM emergency_cases ec
            LEFT JOIN road_nodes nn ON nn.node_id = ec.nearest_node_id
            LEFT JOIN hospitals h ON h.hospital_id = ec.destination_hospital_id
            LEFT JOIN account_risk ar ON ar.user_id = ec.requester_user_id
            LEFT JOIN ambulance_assignments aa ON aa.case_id = ec.case_id AND aa.released_at IS NULL
            LEFT JOIN ambulances amb ON amb.ambulance_id = aa.ambulance_id
            """;

    public Optional<EmergencyCase> findById(Connection conn, long caseId) throws SQLException {
        String sql = BASE_SELECT + " WHERE ec.case_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, caseId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    /**
     * Locks only the emergency_cases row inside an active transaction to avoid outer-join lock contention.
     */
    public Optional<EmergencyCase> findByIdForUpdate(Connection conn, long caseId) throws SQLException {
        String sql = """
                SELECT case_id, case_code, requester_user_id, operator_user_id,
                       source_type, caller_name, caller_phone, patient_name,
                       patient_age, requested_for_other, emergency_category,
                       condition_description, severity_level, operational_zone,
                       location, landmark, nearest_node_id, case_status, destination_hospital_id,
                       suspicious_flagged, suspicious_flag_reason, cancellation_reason,
                       created_at, updated_at
                FROM emergency_cases
                WHERE case_id = ?
                FOR UPDATE
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, caseId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                EmergencyCase ec = new EmergencyCase();
                ec.setCaseId(rs.getLong("case_id"));
                ec.setCaseCode(rs.getString("case_code"));
                ec.setRequesterUserId(DaoHelper.getNullableLong(rs, "requester_user_id"));
                ec.setOperatorUserId(DaoHelper.getNullableLong(rs, "operator_user_id"));
                ec.setSourceType(DaoHelper.getEnum(rs, "source_type", SourceType.class));
                ec.setCallerName(rs.getString("caller_name"));
                ec.setCallerPhone(rs.getString("caller_phone"));
                ec.setPatientName(rs.getString("patient_name"));
                ec.setPatientAge(DaoHelper.getNullableInt(rs, "patient_age"));
                ec.setRequestedForOther(rs.getBoolean("requested_for_other"));
                ec.setEmergencyCategory(DaoHelper.getEnum(rs, "emergency_category", EmergencyCategory.class));
                ec.setConditionDescription(rs.getString("condition_description"));
                ec.setSeverityLevel(rs.getInt("severity_level"));
                ec.setOperationalZone(DaoHelper.getEnum(rs, "operational_zone", OperationalZone.class));
                ec.setLocation(rs.getString("location"));
                ec.setLandmark(rs.getString("landmark"));
                ec.setNearestNodeId(DaoHelper.getNullableLong(rs, "nearest_node_id"));
                ec.setCaseStatus(DaoHelper.getEnum(rs, "case_status", CaseStatus.class));
                ec.setDestinationHospitalId(DaoHelper.getNullableLong(rs, "destination_hospital_id"));
                ec.setSuspiciousFlagged(rs.getBoolean("suspicious_flagged"));
                ec.setSuspiciousFlagReason(rs.getString("suspicious_flag_reason"));
                ec.setCancellationReason(rs.getString("cancellation_reason"));
                ec.setCreatedAt(DaoHelper.getInstant(rs, "created_at"));
                ec.setUpdatedAt(DaoHelper.getInstant(rs, "updated_at"));
                return Optional.of(ec);
            }
        }
    }

    public List<EmergencyCase> findQueueOrdered(Connection conn) throws SQLException {
        String sql = BASE_SELECT + """
                WHERE ec.case_status IN ('SUBMITTED', 'UNDER_REVIEW', 'UNAVAILABLE')
                ORDER BY ec.severity_level DESC, ec.created_at ASC, ec.case_id ASC
                """;
        return queryList(conn, sql);
    }

    public List<EmergencyCase> findAllOrdered(Connection conn) throws SQLException {
        String sql = BASE_SELECT + " ORDER BY ec.severity_level DESC, ec.created_at DESC, ec.case_id DESC";
        return queryList(conn, sql);
    }

    public List<EmergencyCase> findActiveOrdered(Connection conn) throws SQLException {
        String sql = BASE_SELECT + """
                WHERE ec.case_status NOT IN ('COMPLETED', 'CANCELLED')
                ORDER BY ec.severity_level DESC, ec.created_at ASC, ec.case_id ASC
                """;
        return queryList(conn, sql);
    }

    public List<EmergencyCase> findByRequesterUserId(Connection conn, long userId) throws SQLException {
        String sql = BASE_SELECT + " WHERE ec.requester_user_id = ? ORDER BY ec.created_at DESC, ec.case_id DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                List<EmergencyCase> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
                return list;
            }
        }
    }

    public List<EmergencyCase> findByOperatorUserId(Connection conn, long operatorUserId) throws SQLException {
        String sql = BASE_SELECT + " WHERE ec.operator_user_id = ? ORDER BY ec.created_at DESC, ec.case_id DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, operatorUserId);
            try (ResultSet rs = ps.executeQuery()) {
                List<EmergencyCase> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
                return list;
            }
        }
    }

    public List<EmergencyCase> findRecentActiveByPhone(Connection conn, String callerPhone, Instant since)
            throws SQLException {
        String sql = BASE_SELECT + """
                WHERE ec.caller_phone = ?
                  AND ec.case_status NOT IN ('COMPLETED', 'CANCELLED')
                  AND ec.created_at >= ?
                ORDER BY ec.created_at DESC
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, callerPhone);
            ps.setTimestamp(2, Timestamp.from(since));
            try (ResultSet rs = ps.executeQuery()) {
                List<EmergencyCase> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
                return list;
            }
        }
    }

    public List<EmergencyCase> findRecentActiveByRequesterAndLocation(
            Connection conn, long requesterUserId, OperationalZone zone, String location, Instant since)
            throws SQLException {
        String sql = BASE_SELECT + """
                WHERE ec.requester_user_id = ?
                  AND ec.operational_zone = ?
                  AND LOWER(ec.location) = LOWER(?)
                  AND ec.case_status NOT IN ('COMPLETED', 'CANCELLED')
                  AND ec.created_at >= ?
                ORDER BY ec.created_at DESC
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, requesterUserId);
            ps.setString(2, zone.name());
            ps.setString(3, location);
            ps.setTimestamp(4, Timestamp.from(since));
            try (ResultSet rs = ps.executeQuery()) {
                List<EmergencyCase> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
                return list;
            }
        }
    }

    public int countRecentCancellationsByRequester(Connection conn, long requesterUserId, Instant since)
            throws SQLException {
        String sql = """
                SELECT COUNT(*) FROM emergency_cases
                WHERE requester_user_id = ?
                  AND case_status = 'CANCELLED'
                  AND updated_at >= ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, requesterUserId);
            ps.setTimestamp(2, Timestamp.from(since));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public long insert(Connection conn, EmergencyCase ec) throws SQLException {
        String tempCode = "TMP-" + UUID.randomUUID().toString().substring(0, 12);
        String insertSql = """
                INSERT INTO emergency_cases (
                    case_code, requester_user_id, operator_user_id, source_type,
                    caller_name, caller_phone, patient_name, patient_age,
                    requested_for_other, emergency_category, condition_description,
                    severity_level, operational_zone, location, landmark, nearest_node_id,
                    case_status, destination_hospital_id, suspicious_flagged,
                    suspicious_flag_reason
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        long caseId;
        try (PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, tempCode);
            DaoHelper.setNullableLong(ps, 2, ec.getRequesterUserId());
            DaoHelper.setNullableLong(ps, 3, ec.getOperatorUserId());
            ps.setString(4, ec.getSourceType().name());
            ps.setString(5, ec.getCallerName());
            ps.setString(6, ec.getCallerPhone());
            ps.setString(7, ec.getPatientName());
            DaoHelper.setNullableInt(ps, 8, ec.getPatientAge());
            ps.setBoolean(9, ec.isRequestedForOther());
            ps.setString(10, ec.getEmergencyCategory().name());
            ps.setString(11, ec.getConditionDescription());
            ps.setInt(12, ec.getSeverityLevel());
            ps.setString(13, ec.getOperationalZone().name());
            ps.setString(14, ec.getLocation());
            ps.setString(15, ec.getLandmark());
            DaoHelper.setNullableLong(ps, 16, ec.getNearestNodeId());
            ps.setString(17, ec.getCaseStatus().name());
            DaoHelper.setNullableLong(ps, 18, ec.getDestinationHospitalId());
            ps.setBoolean(19, ec.isSuspiciousFlagged());
            DaoHelper.setNullableString(ps, 20, ec.getSuspiciousFlagReason());
            ps.executeUpdate();
            caseId = DaoHelper.extractGeneratedId(ps);
        }

        String formattedCode = CaseCodeGenerator.formatForCaseId(caseId);
        try (PreparedStatement ps = conn.prepareStatement("UPDATE emergency_cases SET case_code = ? WHERE case_id = ?")) {
            ps.setString(1, formattedCode);
            ps.setLong(2, caseId);
            ps.executeUpdate();
        }
        ec.setCaseId(caseId);
        ec.setCaseCode(formattedCode);
        return caseId;
    }

    public void updateStatus(Connection conn, long caseId, CaseStatus newStatus, String cancellationReason)
            throws SQLException {
        String sql = "UPDATE emergency_cases SET case_status = ?, cancellation_reason = COALESCE(?, cancellation_reason) WHERE case_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newStatus.name());
            DaoHelper.setNullableString(ps, 2, cancellationReason);
            ps.setLong(3, caseId);
            ps.executeUpdate();
        }
    }

    public void updateDestinationHospital(Connection conn, long caseId, Long hospitalId) throws SQLException {
        String sql = "UPDATE emergency_cases SET destination_hospital_id = ? WHERE case_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            DaoHelper.setNullableLong(ps, 1, hospitalId);
            ps.setLong(2, caseId);
            ps.executeUpdate();
        }
    }

    public void updateSeverity(Connection conn, long caseId, int newSeverity) throws SQLException {
        String sql = "UPDATE emergency_cases SET severity_level = ? WHERE case_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, newSeverity);
            ps.setLong(2, caseId);
            ps.executeUpdate();
        }
    }

    public void markSuspicious(Connection conn, long caseId, String reason) throws SQLException {
        String sql = "UPDATE emergency_cases SET suspicious_flagged = TRUE, suspicious_flag_reason = ? WHERE case_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, reason);
            ps.setLong(2, caseId);
            ps.executeUpdate();
        }
    }

    private List<EmergencyCase> queryList(Connection conn, String sql) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<EmergencyCase> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        }
    }

    private EmergencyCase mapRow(ResultSet rs) throws SQLException {
        EmergencyCase ec = new EmergencyCase();
        ec.setCaseId(rs.getLong("case_id"));
        ec.setCaseCode(rs.getString("case_code"));
        ec.setRequesterUserId(DaoHelper.getNullableLong(rs, "requester_user_id"));
        ec.setOperatorUserId(DaoHelper.getNullableLong(rs, "operator_user_id"));
        ec.setSourceType(DaoHelper.getEnum(rs, "source_type", SourceType.class));
        ec.setCallerName(rs.getString("caller_name"));
        ec.setCallerPhone(rs.getString("caller_phone"));
        ec.setPatientName(rs.getString("patient_name"));
        ec.setPatientAge(DaoHelper.getNullableInt(rs, "patient_age"));
        ec.setRequestedForOther(rs.getBoolean("requested_for_other"));
        ec.setEmergencyCategory(DaoHelper.getEnum(rs, "emergency_category", EmergencyCategory.class));
        ec.setConditionDescription(rs.getString("condition_description"));
        ec.setSeverityLevel(rs.getInt("severity_level"));
        ec.setOperationalZone(DaoHelper.getEnum(rs, "operational_zone", OperationalZone.class));
        ec.setLocation(rs.getString("location"));
        ec.setLandmark(rs.getString("landmark"));
        ec.setNearestNodeId(DaoHelper.getNullableLong(rs, "nearest_node_id"));
        ec.setNearestNodeName(rs.getString("nearest_node_name"));
        ec.setCaseStatus(DaoHelper.getEnum(rs, "case_status", CaseStatus.class));
        ec.setDestinationHospitalId(DaoHelper.getNullableLong(rs, "destination_hospital_id"));
        ec.setDestinationHospitalName(rs.getString("destination_hospital_name"));
        ec.setSuspiciousFlagged(rs.getBoolean("suspicious_flagged"));
        ec.setSuspiciousFlagReason(rs.getString("suspicious_flag_reason"));
        ec.setCancellationReason(rs.getString("cancellation_reason"));
        ec.setRequesterRiskLevel(DaoHelper.getEnum(rs, "requester_risk_level", RiskLevel.class));
        ec.setAssignedAmbulanceRegNumber(rs.getString("assigned_ambulance_reg"));
        ec.setCreatedAt(DaoHelper.getInstant(rs, "created_at"));
        ec.setUpdatedAt(DaoHelper.getInstant(rs, "updated_at"));
        return ec;
    }
}
