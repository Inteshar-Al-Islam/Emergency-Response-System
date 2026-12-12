package com.emergency.dao.dispatch;

import com.emergency.dao.common.DaoHelper;
import com.emergency.exception.ConcurrencyConflictException;
import com.emergency.model.entity.AmbulanceAssignment;
import com.emergency.model.enums.AmbulanceType;
import com.emergency.model.enums.AssignmentStatus;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AmbulanceAssignmentDao {

    private static final String BASE_SELECT = """
            SELECT aa.assignment_id, aa.case_id, ec.case_code, aa.ambulance_id,
                   amb.registration_number, amb.ambulance_type,
                   aa.dispatcher_id, disp.full_name AS dispatcher_name,
                   aa.personnel_id, pers_user.full_name AS personnel_name,
                   aa.destination_hospital_id, h.hospital_name AS destination_hospital_name,
                   aa.assigned_at, aa.acknowledged_at, aa.released_at,
                   aa.assignment_status, aa.release_reason
            FROM ambulance_assignments aa
            JOIN emergency_cases ec ON ec.case_id = aa.case_id
            JOIN ambulances amb ON amb.ambulance_id = aa.ambulance_id
            JOIN users disp ON disp.user_id = aa.dispatcher_id
            LEFT JOIN ambulance_personnel p ON p.personnel_id = aa.personnel_id
            LEFT JOIN users pers_user ON pers_user.user_id = p.user_id
            LEFT JOIN hospitals h ON h.hospital_id = aa.destination_hospital_id
            """;

    public Optional<AmbulanceAssignment> findById(Connection conn, long assignmentId) throws SQLException {
        String sql = BASE_SELECT + " WHERE aa.assignment_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, assignmentId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public Optional<AmbulanceAssignment> findActiveByCaseId(Connection conn, long caseId) throws SQLException {
        String sql = BASE_SELECT + " WHERE aa.case_id = ? AND aa.released_at IS NULL";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, caseId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public Optional<AmbulanceAssignment> findActiveByAmbulanceId(Connection conn, long ambulanceId)
            throws SQLException {
        String sql = BASE_SELECT + " WHERE aa.ambulance_id = ? AND aa.released_at IS NULL";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, ambulanceId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public Optional<AmbulanceAssignment> findActiveByPersonnelId(Connection conn, long personnelId)
            throws SQLException {
        String sql = BASE_SELECT + """
                WHERE aa.released_at IS NULL
                  AND (aa.personnel_id = ? OR amb.assigned_personnel_id = ?)
                ORDER BY aa.assigned_at DESC
                LIMIT 1
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, personnelId);
            ps.setLong(2, personnelId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public List<AmbulanceAssignment> findByPersonnelHistory(Connection conn, long personnelId) throws SQLException {
        String sql = BASE_SELECT + """
                WHERE aa.personnel_id = ? OR amb.assigned_personnel_id = ?
                ORDER BY aa.assigned_at DESC, aa.assignment_id DESC
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, personnelId);
            ps.setLong(2, personnelId);
            try (ResultSet rs = ps.executeQuery()) {
                List<AmbulanceAssignment> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
                return list;
            }
        }
    }

    public List<AmbulanceAssignment> findActiveAssignments(Connection conn) throws SQLException {
        String sql = BASE_SELECT + " WHERE aa.released_at IS NULL ORDER BY aa.assigned_at DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<AmbulanceAssignment> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        }
    }

    public List<AmbulanceAssignment> findByCaseId(Connection conn, long caseId) throws SQLException {
        String sql = BASE_SELECT + " WHERE aa.case_id = ? ORDER BY aa.assigned_at DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, caseId);
            try (ResultSet rs = ps.executeQuery()) {
                List<AmbulanceAssignment> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
                return list;
            }
        }
    }

    public long insert(Connection conn, AmbulanceAssignment assignment) throws SQLException {
        String sql = """
                INSERT INTO ambulance_assignments (
                    case_id, ambulance_id, dispatcher_id, personnel_id,
                    destination_hospital_id, assignment_status
                ) VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, assignment.getCaseId());
            ps.setLong(2, assignment.getAmbulanceId());
            ps.setLong(3, assignment.getDispatcherId());
            DaoHelper.setNullableLong(ps, 4, assignment.getPersonnelId());
            DaoHelper.setNullableLong(ps, 5, assignment.getDestinationHospitalId());
            ps.setString(6, assignment.getAssignmentStatus().name());
            ps.executeUpdate();
            long id = DaoHelper.extractGeneratedId(ps);
            assignment.setAssignmentId(id);
            return id;
        } catch (SQLIntegrityConstraintViolationException ex) {
            throw new ConcurrencyConflictException(
                    "Concurrent dispatch conflict: this ambulance or case already has an active assignment.", ex);
        }
    }

    public void updateProgress(
            Connection conn,
            long assignmentId,
            AssignmentStatus status,
            Instant acknowledgedAt,
            Instant releasedAt,
            String releaseReason) throws SQLException {
        String sql = """
                UPDATE ambulance_assignments
                SET assignment_status = ?,
                    acknowledged_at = COALESCE(?, acknowledged_at),
                    released_at = ?,
                    release_reason = COALESCE(?, release_reason)
                WHERE assignment_id = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            DaoHelper.setNullableTimestamp(ps, 2, acknowledgedAt);
            DaoHelper.setNullableTimestamp(ps, 3, releasedAt);
            DaoHelper.setNullableString(ps, 4, releaseReason);
            ps.setLong(5, assignmentId);
            ps.executeUpdate();
        }
    }

    private AmbulanceAssignment mapRow(ResultSet rs) throws SQLException {
        AmbulanceAssignment aa = new AmbulanceAssignment();
        aa.setAssignmentId(rs.getLong("assignment_id"));
        aa.setCaseId(rs.getLong("case_id"));
        aa.setCaseCode(rs.getString("case_code"));
        aa.setAmbulanceId(rs.getLong("ambulance_id"));
        aa.setAmbulanceRegistrationNumber(rs.getString("registration_number"));
        aa.setAmbulanceType(DaoHelper.getEnum(rs, "ambulance_type", AmbulanceType.class));
        aa.setDispatcherId(rs.getLong("dispatcher_id"));
        aa.setDispatcherName(rs.getString("dispatcher_name"));
        aa.setPersonnelId(DaoHelper.getNullableLong(rs, "personnel_id"));
        aa.setPersonnelName(rs.getString("personnel_name"));
        aa.setDestinationHospitalId(DaoHelper.getNullableLong(rs, "destination_hospital_id"));
        aa.setDestinationHospitalName(rs.getString("destination_hospital_name"));
        aa.setAssignedAt(DaoHelper.getInstant(rs, "assigned_at"));
        aa.setAcknowledgedAt(DaoHelper.getInstant(rs, "acknowledged_at"));
        aa.setReleasedAt(DaoHelper.getInstant(rs, "released_at"));
        aa.setAssignmentStatus(DaoHelper.getEnum(rs, "assignment_status", AssignmentStatus.class));
        aa.setReleaseReason(rs.getString("release_reason"));
        return aa;
    }
}
