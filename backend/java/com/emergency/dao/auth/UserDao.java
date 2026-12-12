package com.emergency.dao.auth;

import com.emergency.dao.common.DaoHelper;
import com.emergency.model.entity.User;
import com.emergency.model.enums.AccountStatus;
import com.emergency.model.enums.RoleType;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UserDao {

    private static final String BASE_SELECT = """
            SELECT u.user_id, u.full_name, u.phone, u.email, u.password_hash,
                   u.role_id, r.role_name, u.account_status, u.created_at, u.updated_at
            FROM users u
            JOIN roles r ON r.role_id = u.role_id
            """;

    public Optional<User> findById(Connection conn, long userId) throws SQLException {
        String sql = BASE_SELECT + " WHERE u.user_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public Optional<User> findByLoginIdentifier(Connection conn, String identifier) throws SQLException {
        String sql = BASE_SELECT + " WHERE LOWER(u.email) = LOWER(?) OR u.phone = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, identifier);
            ps.setString(2, identifier);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public boolean existsByPhoneOrEmail(Connection conn, String phone, String email) throws SQLException {
        String sql = "SELECT 1 FROM users WHERE phone = ? OR (? IS NOT NULL AND LOWER(email) = LOWER(?)) LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, phone);
            DaoHelper.setNullableString(ps, 2, email);
            DaoHelper.setNullableString(ps, 3, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public long insert(Connection conn, User user) throws SQLException {
        String sql = """
                INSERT INTO users (full_name, phone, email, password_hash, role_id, account_status)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getFullName());
            ps.setString(2, user.getPhone());
            DaoHelper.setNullableString(ps, 3, user.getEmail());
            ps.setString(4, user.getPasswordHash());
            ps.setLong(5, user.getRoleId());
            ps.setString(6, user.getAccountStatus().name());
            ps.executeUpdate();
            long id = DaoHelper.extractGeneratedId(ps);
            user.setUserId(id);
            return id;
        }
    }

    public void updateAccountStatus(Connection conn, long userId, AccountStatus status) throws SQLException {
        String sql = "UPDATE users SET account_status = ? WHERE user_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setLong(2, userId);
            ps.executeUpdate();
        }
    }

    public void updateBasicDetails(Connection conn, long userId, String fullName, String phone, String email)
            throws SQLException {
        String sql = "UPDATE users SET full_name = ?, phone = ?, email = ? WHERE user_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fullName);
            ps.setString(2, phone);
            DaoHelper.setNullableString(ps, 3, email);
            ps.setLong(4, userId);
            ps.executeUpdate();
        }
    }

    public List<User> findAll(Connection conn) throws SQLException {
        String sql = BASE_SELECT + " ORDER BY u.created_at DESC, u.user_id DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<User> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        }
    }

    public List<User> findByRole(Connection conn, RoleType roleType) throws SQLException {
        String sql = BASE_SELECT + " WHERE r.role_name = ? ORDER BY u.full_name ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, roleType.name());
            try (ResultSet rs = ps.executeQuery()) {
                List<User> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
                return list;
            }
        }
    }

    private User mapRow(ResultSet rs) throws SQLException {
        User u = new User();
        u.setUserId(rs.getLong("user_id"));
        u.setFullName(rs.getString("full_name"));
        u.setPhone(rs.getString("phone"));
        u.setEmail(rs.getString("email"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setRoleId(rs.getLong("role_id"));
        u.setRoleType(DaoHelper.getEnum(rs, "role_name", RoleType.class));
        u.setAccountStatus(DaoHelper.getEnum(rs, "account_status", AccountStatus.class));
        u.setCreatedAt(DaoHelper.getInstant(rs, "created_at"));
        u.setUpdatedAt(DaoHelper.getInstant(rs, "updated_at"));
        return u;
    }
}
