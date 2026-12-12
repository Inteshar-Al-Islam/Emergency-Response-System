package com.emergency.dao.dispatch;

import com.emergency.dao.common.DaoHelper;
import com.emergency.model.entity.Hospital;
import com.emergency.model.enums.HospitalType;
import com.emergency.model.enums.OperationalZone;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class HospitalDao {

    private static final String BASE_SELECT = """
            SELECT hospital_id, hospital_name, operational_zone, address, contact_number,
                   hospital_type, active_status, created_at, updated_at
            FROM hospitals
            """;

    public Optional<Hospital> findById(Connection conn, long hospitalId) throws SQLException {
        String sql = BASE_SELECT + " WHERE hospital_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, hospitalId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public List<Hospital> findAll(Connection conn, boolean activeOnly) throws SQLException {
        String sql = BASE_SELECT
                + (activeOnly ? " WHERE active_status = TRUE " : "")
                + " ORDER BY operational_zone ASC, hospital_name ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Hospital> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        }
    }

    public long insert(Connection conn, Hospital hospital) throws SQLException {
        String sql = """
                INSERT INTO hospitals (hospital_name, operational_zone, address, contact_number, hospital_type, active_status)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, hospital.getHospitalName());
            ps.setString(2, hospital.getOperationalZone().name());
            ps.setString(3, hospital.getAddress());
            ps.setString(4, hospital.getContactNumber());
            ps.setString(5, hospital.getHospitalType().name());
            ps.setBoolean(6, hospital.isActiveStatus());
            ps.executeUpdate();
            long id = DaoHelper.extractGeneratedId(ps);
            hospital.setHospitalId(id);
            return id;
        }
    }

    public void update(Connection conn, Hospital hospital) throws SQLException {
        String sql = """
                UPDATE hospitals
                SET hospital_name = ?, operational_zone = ?, address = ?,
                    contact_number = ?, hospital_type = ?, active_status = ?
                WHERE hospital_id = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, hospital.getHospitalName());
            ps.setString(2, hospital.getOperationalZone().name());
            ps.setString(3, hospital.getAddress());
            ps.setString(4, hospital.getContactNumber());
            ps.setString(5, hospital.getHospitalType().name());
            ps.setBoolean(6, hospital.isActiveStatus());
            ps.setLong(7, hospital.getHospitalId());
            ps.executeUpdate();
        }
    }

    private Hospital mapRow(ResultSet rs) throws SQLException {
        Hospital h = new Hospital();
        h.setHospitalId(rs.getLong("hospital_id"));
        h.setHospitalName(rs.getString("hospital_name"));
        h.setOperationalZone(DaoHelper.getEnum(rs, "operational_zone", OperationalZone.class));
        h.setAddress(rs.getString("address"));
        h.setContactNumber(rs.getString("contact_number"));
        h.setHospitalType(DaoHelper.getEnum(rs, "hospital_type", HospitalType.class));
        h.setActiveStatus(rs.getBoolean("active_status"));
        h.setCreatedAt(DaoHelper.getInstant(rs, "created_at"));
        h.setUpdatedAt(DaoHelper.getInstant(rs, "updated_at"));
        return h;
    }
}
