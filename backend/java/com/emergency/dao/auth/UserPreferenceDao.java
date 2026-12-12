package com.emergency.dao.auth;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/**
 * JDBC DAO persisting per-user desktop appearance and layout preferences in MariaDB InnoDB.
 */
public class UserPreferenceDao {

    public record UserPreference(String themeName, boolean sidebarCollapsed) {
    }

    public Optional<UserPreference> findByUserId(Connection conn, long userId) throws SQLException {
        String sql = "SELECT theme_name, sidebar_collapsed FROM user_preferences WHERE user_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new UserPreference(
                            rs.getString("theme_name"),
                            rs.getBoolean("sidebar_collapsed")));
                }
                return Optional.empty();
            }
        }
    }

    public void upsert(Connection conn, long userId, String themeName, boolean sidebarCollapsed) throws SQLException {
        String sql = """
                INSERT INTO user_preferences (user_id, theme_name, sidebar_collapsed)
                VALUES (?, ?, ?)
                ON DUPLICATE KEY UPDATE
                    theme_name = VALUES(theme_name),
                    sidebar_collapsed = VALUES(sidebar_collapsed)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setString(2, themeName);
            ps.setBoolean(3, sidebarCollapsed);
            ps.executeUpdate();
        }
    }
}
