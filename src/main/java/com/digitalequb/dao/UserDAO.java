package com.digitalequb.dao;

import com.digitalequb.model.Role;
import com.digitalequb.model.User;
import com.digitalequb.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.Optional;

public class UserDAO {

    private static final String INSERT = """
            INSERT INTO users (username, email, password_hash, first_name, last_name, role)
            VALUES (?, ?, ?, ?, ?, ?)
            """;

    private static final String FIND_BY_USERNAME = """
            SELECT id, username, email, password_hash, first_name, last_name, role, created_at
            FROM users
            WHERE username = ?
            """;

    private static final String FIND_BY_ID = """
            SELECT id, username, email, password_hash, first_name, last_name, role, created_at
            FROM users
            WHERE id = ?
            """;

    private static final String UPDATE_PROFILE = """
            UPDATE users
            SET username = ?, first_name = ?, last_name = ?, email = ?
            WHERE id = ?
            """;

    private static final String UPDATE_PASSWORD = """
            UPDATE users
            SET password_hash = ?
            WHERE id = ?
            """;

    private static final String EXISTS_USERNAME = "SELECT 1 FROM users WHERE username = ? LIMIT 1";
    private static final String EXISTS_EMAIL = "SELECT 1 FROM users WHERE email = ? LIMIT 1";
    private static final String EXISTS_EMAIL_OTHER = """
            SELECT 1 FROM users WHERE email = ? AND id <> ? LIMIT 1
            """;

    private static final String EXISTS_USERNAME_OTHER = """
            SELECT 1 FROM users WHERE username = ? AND id <> ? LIMIT 1
            """;

    public long insert(User user) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, user.getUsername());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getPasswordHash());
            ps.setString(4, user.getFirstName());
            ps.setString(5, user.getLastName());
            ps.setString(6, user.getRole().name());

            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new SQLException("Insert user failed, no rows affected.");
            }

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
                throw new SQLException("Insert user failed, no ID obtained.");
            }
        }
    }

    public Optional<User> findByUsername(String username) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(FIND_BY_USERNAME)) {

            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        }
    }

    public boolean existsByUsername(String username) throws SQLException {
        return exists(EXISTS_USERNAME, username);
    }

    public boolean existsByEmail(String email) throws SQLException {
        return exists(EXISTS_EMAIL, email);
    }

    public boolean existsByEmailForOtherUser(String email, long userId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(EXISTS_EMAIL_OTHER)) {
            ps.setString(1, email.trim().toLowerCase());
            ps.setLong(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public Optional<User> findById(long userId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(FIND_BY_ID)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        }
    }

    public boolean existsByUsernameForOtherUser(String username, long userId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(EXISTS_USERNAME_OTHER)) {
            ps.setString(1, username.trim());
            ps.setLong(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void updateProfile(long userId, String username, String firstName, String lastName, String email)
            throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(UPDATE_PROFILE)) {
            ps.setString(1, username);
            ps.setString(2, firstName);
            ps.setString(3, lastName);
            ps.setString(4, email);
            ps.setLong(5, userId);
            ps.executeUpdate();
        }
    }

    public void updatePassword(long userId, String passwordHash) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(UPDATE_PASSWORD)) {
            ps.setString(1, passwordHash);
            ps.setLong(2, userId);
            ps.executeUpdate();
        }
    }

    private boolean exists(String sql, String value) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, value);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private User mapRow(ResultSet rs) throws SQLException {
        User user = new User();
        user.setId(rs.getLong("id"));
        user.setUsername(rs.getString("username"));
        user.setEmail(rs.getString("email"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setFirstName(rs.getString("first_name"));
        user.setLastName(rs.getString("last_name"));
        user.setRole(Role.valueOf(rs.getString("role")));

        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) {
            user.setCreatedAt(createdAt.toLocalDateTime());
        }
        return user;
    }
}