package com.emergency.dao.dispatch;

import com.emergency.dao.common.DaoHelper;
import com.emergency.model.entity.Ambulance;
import com.emergency.model.enums.AmbulanceStatus;
import com.emergency.model.enums.AmbulanceType;
import com.emergency.model.enums.OperationalZone;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AmbulanceDao {

    private static final String BASE_SELECT = """
            SELECT a.ambulance_id, a.registration_number, a.ambulance_type, a.operational_zone,
                   a.operational_status, a.assigned_personnel_id,
                   u.full_name AS personnel_name, p.employee_code AS personnel_code,
                   a.base_node_id, bn.node_name AS base_node_name,
                   a.notes, a.active_status, a.created_at, a.updated_at
            FROM ambulances a
            LEFT JOIN ambulance_personnel p ON p.personnel_id = a.assigned_personnel_id
            LEFT JOIN users u ON u.user_id = p.user_id
            LEFT JOIN road_nodes bn ON bn.node_id = a.base_node_id
            """;

    public Optional<Ambulance> findById(Connection conn, long ambulanceId) throws SQLException {
        String sql = BASE_SELECT + " WHERE a.ambulance_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, ambulanceId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    /**
     * Acquires an InnoDB row lock (FOR UPDATE) inside an active transaction to prevent double-assignment races.
     */
    public Optional<Ambulance> findByIdForUpdate(Connection conn, long ambulanceId) throws SQLException {
        String sql = BASE_SELECT + " WHERE a.ambulance_id = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, ambulanceId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public List<Ambulance> findAll(Connection conn, boolean activeOnly) throws SQLException {
        String sql = BASE_SELECT
                + (activeOnly ? " WHERE a.active_status = TRUE " : "")
                + " ORDER BY a.operational_zone ASC, a.registration_number ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Ambulance> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        }
    }

    public List<Ambulance> findAvailable(Connection conn) throws SQLException {
        String sql = BASE_SELECT
                + " WHERE a.active_status = TRUE AND a.operational_status = 'AVAILABLE' "
                + " ORDER BY a.operational_zone ASC, a.ambulance_type ASC, a.registration_number ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Ambulance> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        }
    }

    public List<Ambulance> findByAssignedPersonnel(Connection conn, long personnelId) throws SQLException {
        String sql = BASE_SELECT + " WHERE a.assigned_personnel_id = ? AND a.active_status = TRUE ORDER BY a.ambulance_id ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, personnelId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Ambulance> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
                return list;
            }
        }
    }

    public long insert(Connection conn, Ambulance ambulance) throws SQLException {
        String sql = """
                INSERT INTO ambulances (
                    registration_number, ambulance_type, operational_zone,
                    operational_status, assigned_personnel_id, base_node_id, notes, active_status
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, ambulance.getRegistrationNumber());
            ps.setString(2, ambulance.getAmbulanceType().name());
            ps.setString(3, ambulance.getOperationalZone().name());
            ps.setString(4, ambulance.getOperationalStatus().name());
            DaoHelper.setNullableLong(ps, 5, ambulance.getAssignedPersonnelId());
            DaoHelper.setNullableLong(ps, 6, ambulance.getBaseNodeId());
            DaoHelper.setNullableString(ps, 7, ambulance.getNotes());
            ps.setBoolean(8, ambulance.isActiveStatus());
            ps.executeUpdate();
            long id = DaoHelper.extractGeneratedId(ps);
            ambulance.setAmbulanceId(id);
            return id;
        }
    }

    public void updateDetails(Connection conn, Ambulance ambulance) throws SQLException {
        String sql = """
                UPDATE ambulances
                SET registration_number = ?, ambulance_type = ?, operational_zone = ?,
                    operational_status = ?, assigned_personnel_id = ?, notes = ?, active_status = ?
                WHERE ambulance_id = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ambulance.getRegistrationNumber());
            ps.setString(2, ambulance.getAmbulanceType().name());
            ps.setString(3, ambulance.getOperationalZone().name());
            ps.setString(4, ambulance.getOperationalStatus().name());
            DaoHelper.setNullableLong(ps, 5, ambulance.getAssignedPersonnelId());
            DaoHelper.setNullableString(ps, 6, ambulance.getNotes());
            ps.setBoolean(7, ambulance.isActiveStatus());
            ps.setLong(8, ambulance.getAmbulanceId());
            ps.executeUpdate();
        }
    }

    public void updateOperationalStatus(Connection conn, long ambulanceId, AmbulanceStatus status)
            throws SQLException {
        String sql = "UPDATE ambulances SET operational_status = ? WHERE ambulance_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setLong(2, ambulanceId);
            ps.executeUpdate();
        }
    }

    private Ambulance mapRow(ResultSet rs) throws SQLException {
        Ambulance a = new Ambulance();
        a.setAmbulanceId(rs.getLong("ambulance_id"));
        a.setRegistrationNumber(rs.getString("registration_number"));
        a.setAmbulanceType(DaoHelper.getEnum(rs, "ambulance_type", AmbulanceType.class));
        a.setOperationalZone(DaoHelper.getEnum(rs, "operational_zone", OperationalZone.class));
        a.setOperationalStatus(DaoHelper.getEnum(rs, "operational_status", AmbulanceStatus.class));
        a.setAssignedPersonnelId(DaoHelper.getNullableLong(rs, "assigned_personnel_id"));
        a.setAssignedPersonnelName(rs.getString("personnel_name"));
        a.setAssignedPersonnelEmployeeCode(rs.getString("personnel_code"));
        a.setBaseNodeId(DaoHelper.getNullableLong(rs, "base_node_id"));
        a.setBaseNodeName(rs.getString("base_node_name"));
        a.setNotes(rs.getString("notes"));
        a.setActiveStatus(rs.getBoolean("active_status"));
        a.setCreatedAt(DaoHelper.getInstant(rs, "created_at"));
        a.setUpdatedAt(DaoHelper.getInstant(rs, "updated_at"));
        return a;
    }
}
