package com.emergency.dao.dispatch;

import com.emergency.dao.common.DaoHelper;
import com.emergency.model.entity.AmbulancePersonnel;
import com.emergency.model.enums.EmploymentStatus;
import com.emergency.model.enums.QualificationLevel;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AmbulancePersonnelDao {

    private static final String BASE_SELECT = """
            SELECT p.personnel_id, p.user_id, u.full_name, p.employee_code,
                   p.contact_number, p.qualification_level, p.employment_status,
                   p.created_at, p.updated_at
            FROM ambulance_personnel p
            JOIN users u ON u.user_id = p.user_id
            """;

    public Optional<AmbulancePersonnel> findById(Connection conn, long personnelId) throws SQLException {
        String sql = BASE_SELECT + " WHERE p.personnel_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, personnelId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public Optional<AmbulancePersonnel> findByUserId(Connection conn, long userId) throws SQLException {
        String sql = BASE_SELECT + " WHERE p.user_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public List<AmbulancePersonnel> findAll(Connection conn, boolean activeOnly) throws SQLException {
        String sql = BASE_SELECT
                + (activeOnly ? " WHERE p.employment_status = 'ACTIVE' AND u.account_status = 'ACTIVE' " : "")
                + " ORDER BY u.full_name ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<AmbulancePersonnel> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        }
    }

    public long insert(Connection conn, AmbulancePersonnel personnel) throws SQLException {
        String sql = """
                INSERT INTO ambulance_personnel (user_id, employee_code, contact_number, qualification_level, employment_status)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, personnel.getUserId());
            ps.setString(2, personnel.getEmployeeCode());
            ps.setString(3, personnel.getContactNumber());
            ps.setString(4, personnel.getQualificationLevel().name());
            ps.setString(5, personnel.getEmploymentStatus().name());
            ps.executeUpdate();
            long id = DaoHelper.extractGeneratedId(ps);
            personnel.setPersonnelId(id);
            return id;
        }
    }

    public void updateStatus(Connection conn, long personnelId, EmploymentStatus status) throws SQLException {
        String sql = "UPDATE ambulance_personnel SET employment_status = ? WHERE personnel_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setLong(2, personnelId);
            ps.executeUpdate();
        }
    }

    private AmbulancePersonnel mapRow(ResultSet rs) throws SQLException {
        AmbulancePersonnel p = new AmbulancePersonnel();
        p.setPersonnelId(rs.getLong("personnel_id"));
        p.setUserId(rs.getLong("user_id"));
        p.setFullName(rs.getString("full_name"));
        p.setEmployeeCode(rs.getString("employee_code"));
        p.setContactNumber(rs.getString("contact_number"));
        p.setQualificationLevel(DaoHelper.getEnum(rs, "qualification_level", QualificationLevel.class));
        p.setEmploymentStatus(DaoHelper.getEnum(rs, "employment_status", EmploymentStatus.class));
        p.setCreatedAt(DaoHelper.getInstant(rs, "created_at"));
        p.setUpdatedAt(DaoHelper.getInstant(rs, "updated_at"));
        return p;
    }
}
