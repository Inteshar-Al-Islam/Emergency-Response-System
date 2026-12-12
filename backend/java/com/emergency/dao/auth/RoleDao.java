package com.emergency.dao.auth;

import com.emergency.model.entity.Role;
import com.emergency.model.enums.RoleType;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class RoleDao {

    public Optional<Role> findByRoleType(Connection conn, RoleType roleType) throws SQLException {
        String sql = "SELECT role_id, role_name, description FROM roles WHERE role_name = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, roleType.name());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new Role(
                            rs.getLong("role_id"),
                            RoleType.valueOf(rs.getString("role_name")),
                            rs.getString("description")
                    ));
                }
                return Optional.empty();
            }
        }
    }
}
