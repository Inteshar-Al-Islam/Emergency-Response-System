package com.emergency.dao.auth;

import com.emergency.dao.common.DaoHelper;
import com.emergency.model.entity.UserProfile;
import com.emergency.model.enums.OperationalZone;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class UserProfileDao {

    public Optional<UserProfile> findByUserId(Connection conn, long userId) throws SQLException {
        String sql = """
                SELECT user_id, default_zone, address_line, landmark_note,
                       emergency_contact_name, emergency_contact_phone, updated_at
                FROM user_profiles
                WHERE user_id = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                UserProfile p = new UserProfile();
                p.setUserId(rs.getLong("user_id"));
                p.setDefaultZone(DaoHelper.getEnum(rs, "default_zone", OperationalZone.class));
                p.setAddressLine(rs.getString("address_line"));
                p.setLandmarkNote(rs.getString("landmark_note"));
                p.setEmergencyContactName(rs.getString("emergency_contact_name"));
                p.setEmergencyContactPhone(rs.getString("emergency_contact_phone"));
                p.setUpdatedAt(DaoHelper.getInstant(rs, "updated_at"));
                return Optional.of(p);
            }
        }
    }

    public void upsert(Connection conn, UserProfile profile) throws SQLException {
        String sql = """
                INSERT INTO user_profiles (
                    user_id, default_zone, address_line, landmark_note,
                    emergency_contact_name, emergency_contact_phone
                ) VALUES (?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                    default_zone = VALUES(default_zone),
                    address_line = VALUES(address_line),
                    landmark_note = VALUES(landmark_note),
                    emergency_contact_name = VALUES(emergency_contact_name),
                    emergency_contact_phone = VALUES(emergency_contact_phone)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, profile.getUserId());
            DaoHelper.setNullableString(ps, 2,
                    profile.getDefaultZone() == null ? null : profile.getDefaultZone().name());
            DaoHelper.setNullableString(ps, 3, profile.getAddressLine());
            DaoHelper.setNullableString(ps, 4, profile.getLandmarkNote());
            DaoHelper.setNullableString(ps, 5, profile.getEmergencyContactName());
            DaoHelper.setNullableString(ps, 6, profile.getEmergencyContactPhone());
            ps.executeUpdate();
        }
    }
}
