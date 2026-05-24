package com.digitalequb.dao;

import com.digitalequb.model.EqubGroup;
import com.digitalequb.model.JoinRequest;
import com.digitalequb.model.JoinRequestStatus;
import com.digitalequb.model.Notification;
import com.digitalequb.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JoinRequestDAO {

    private static final String INSERT_REQUEST = """
            INSERT INTO join_requests (user_id, group_id, status, national_id_file_path)
            VALUES (?, ?, 'PENDING', ?)
            """;

    private static final String UPDATE_REVIEW = """
            UPDATE join_requests
            SET status = ?, admin_review_message = ?, reviewed_at = NOW()
            WHERE id = ?
            """;

    private static final String PENDING_EXISTS = """
            SELECT 1 FROM join_requests
            WHERE user_id = ? AND group_id = ? AND status = 'PENDING'
            LIMIT 1
            """;

    private static final String IS_MEMBER = """
            SELECT 1 FROM group_members WHERE group_id = ? AND user_id = ? LIMIT 1
            """;

    private static final String IS_GROUP_ADMIN_ANYWHERE = """
            SELECT 1 FROM group_members WHERE user_id = ? AND member_role = 'GROUP_ADMIN' LIMIT 1
            """;

    private static final String REQUEST_COLUMNS = """
            jr.id, jr.user_id, jr.group_id, jr.status, jr.request_date,
            jr.national_id_file_path, jr.admin_review_message, jr.reviewed_at,
            u.username, CONCAT(u.first_name, ' ', u.last_name) AS user_full_name,
            g.group_name
            """;

    private static final String FIND_BY_ID = """
            SELECT """ + " " + REQUEST_COLUMNS + """
            FROM join_requests jr
            INNER JOIN users u ON u.id = jr.user_id
            INNER JOIN equb_groups g ON g.id = jr.group_id
            WHERE jr.id = ?
            """;

    private static final String MY_REQUESTS = """
            SELECT """ + " " + REQUEST_COLUMNS + """
            FROM join_requests jr
            INNER JOIN users u ON u.id = jr.user_id
            INNER JOIN equb_groups g ON g.id = jr.group_id
            WHERE jr.user_id = ?
            ORDER BY jr.request_date DESC
            """;

    private static final String PENDING_FOR_GROUP_ADMIN = """
            SELECT """ + " " + REQUEST_COLUMNS + """
            FROM join_requests jr
            INNER JOIN users u ON u.id = jr.user_id
            INNER JOIN equb_groups g ON g.id = jr.group_id
            INNER JOIN group_members gm ON gm.group_id = jr.group_id
            WHERE jr.status = 'PENDING'
              AND gm.user_id = ?
              AND gm.member_role = 'GROUP_ADMIN'
            ORDER BY jr.request_date DESC
            """;

    private static final String PENDING_FOR_APP_ADMIN = """
            SELECT """ + " " + REQUEST_COLUMNS + """
            FROM join_requests jr
            INNER JOIN users u ON u.id = jr.user_id
            INNER JOIN equb_groups g ON g.id = jr.group_id
            WHERE jr.status = 'PENDING'
            ORDER BY jr.request_date DESC
            """;

    private static final String GROUPS_NOT_MEMBER = """
            SELECT g.id, g.group_name, g.description, g.contribution_amount, g.max_members,
                   g.current_members, g.created_by, g.created_at
            FROM equb_groups g
            WHERE g.id NOT IN (
                SELECT group_id FROM group_members WHERE user_id = ?
            )
            ORDER BY g.group_name ASC
            """;

    private static final String FIND_GROUP = """
            SELECT id, group_name, description, contribution_amount, max_members,
                   current_members, created_by, created_at
            FROM equb_groups WHERE id = ?
            """;

    private static final String GROUP_ADMIN_IDS = """
            SELECT user_id FROM group_members
            WHERE group_id = ? AND member_role = 'GROUP_ADMIN'
            """;

    private static final String INSERT_NOTIFICATION = """
            INSERT INTO notifications (user_id, message, is_read)
            VALUES (?, ?, 0)
            """;

    private static final String NOTIFICATIONS_BY_USER = """
            SELECT id, user_id, message, is_read, created_at
            FROM notifications
            WHERE user_id = ?
            ORDER BY created_at DESC
            LIMIT 50
            """;

    private static final String COUNT_UNREAD = """
            SELECT COUNT(*) FROM notifications WHERE user_id = ? AND is_read = 0
            """;

    private static final String MARK_ALL_READ = """
            UPDATE notifications SET is_read = 1 WHERE user_id = ? AND is_read = 0
            """;

    public long insertRequest(long userId, long groupId, String nationalIdFilePath) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT_REQUEST, Statement.RETURN_GENERATED_KEYS)) {

            ps.setLong(1, userId);
            ps.setLong(2, groupId);
            ps.setString(3, nationalIdFilePath);
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
                throw new SQLException("Insert join request failed.");
            }
        }
    }

    public void updateReview(long requestId, JoinRequestStatus status, String reviewMessage) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(UPDATE_REVIEW)) {
            ps.setString(1, status.name());
            if (reviewMessage == null || reviewMessage.isBlank()) {
                ps.setNull(2, Types.VARCHAR);
            } else {
                ps.setString(2, reviewMessage.trim());
            }
            ps.setLong(3, requestId);
            ps.executeUpdate();
        }
    }

    public boolean hasPendingRequest(long userId, long groupId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(PENDING_EXISTS)) {
            ps.setLong(1, userId);
            ps.setLong(2, groupId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean isMember(long groupId, long userId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(IS_MEMBER)) {
            ps.setLong(1, groupId);
            ps.setLong(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean isGroupAdminAnywhere(long userId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(IS_GROUP_ADMIN_ANYWHERE)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public Optional<JoinRequest> findById(long requestId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(FIND_BY_ID)) {
            ps.setLong(1, requestId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRequest(rs));
                }
                return Optional.empty();
            }
        }
    }

    public List<JoinRequest> findMyRequests(long userId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(MY_REQUESTS)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return mapRequests(rs);
            }
        }
    }

    public List<JoinRequest> findPendingForGroupAdmin(long adminUserId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(PENDING_FOR_GROUP_ADMIN)) {
            ps.setLong(1, adminUserId);
            try (ResultSet rs = ps.executeQuery()) {
                return mapRequests(rs);
            }
        }
    }

    public List<JoinRequest> findPendingForAppAdmin() throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(PENDING_FOR_APP_ADMIN);
             ResultSet rs = ps.executeQuery()) {
            return mapRequests(rs);
        }
    }

    public List<EqubGroup> findGroupsNotMember(long userId) throws SQLException {
        List<EqubGroup> groups = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(GROUPS_NOT_MEMBER)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    groups.add(mapGroup(rs));
                }
            }
        }
        return groups;
    }

    public Optional<EqubGroup> findGroupById(long groupId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(FIND_GROUP)) {
            ps.setLong(1, groupId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapGroup(rs));
                }
                return Optional.empty();
            }
        }
    }

    public List<Long> findGroupAdminUserIds(long groupId) throws SQLException {
        List<Long> ids = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(GROUP_ADMIN_IDS)) {
            ps.setLong(1, groupId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getLong("user_id"));
                }
            }
        }
        return ids;
    }

    public void insertNotification(long userId, String message) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT_NOTIFICATION)) {
            ps.setLong(1, userId);
            ps.setString(2, message);
            ps.executeUpdate();
        }
    }

    public List<Notification> findNotifications(long userId) throws SQLException {
        List<Notification> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(NOTIFICATIONS_BY_USER)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Notification n = new Notification();
                    n.setId(rs.getLong("id"));
                    n.setUserId(rs.getLong("user_id"));
                    n.setMessage(rs.getString("message"));
                    n.setRead(rs.getBoolean("is_read"));
                    Timestamp ts = rs.getTimestamp("created_at");
                    if (ts != null) {
                        n.setCreatedAt(ts.toLocalDateTime());
                    }
                    list.add(n);
                }
            }
        }
        return list;
    }

    public int countUnreadNotifications(long userId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(COUNT_UNREAD)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
                return 0;
            }
        }
    }

    public void markAllNotificationsRead(long userId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(MARK_ALL_READ)) {
            ps.setLong(1, userId);
            ps.executeUpdate();
        }
    }

    private List<JoinRequest> mapRequests(ResultSet rs) throws SQLException {
        List<JoinRequest> list = new ArrayList<>();
        while (rs.next()) {
            list.add(mapRequest(rs));
        }
        return list;
    }

    private JoinRequest mapRequest(ResultSet rs) throws SQLException {
        JoinRequest request = new JoinRequest();
        request.setId(rs.getLong("id"));
        request.setUserId(rs.getLong("user_id"));
        request.setGroupId(rs.getLong("group_id"));
        request.setStatus(parseStatus(rs.getString("status")));
        Timestamp ts = rs.getTimestamp("request_date");
        if (ts != null) {
            request.setRequestDate(ts.toLocalDateTime());
        }
        request.setUsername(rs.getString("username"));
        request.setUserFullName(rs.getString("user_full_name"));
        request.setGroupName(rs.getString("group_name"));

        if (hasColumn(rs, "national_id_file_path")) {
            request.setNationalIdFilePath(rs.getString("national_id_file_path"));
        }
        if (hasColumn(rs, "admin_review_message")) {
            request.setAdminReviewMessage(rs.getString("admin_review_message"));
        }
        if (hasColumn(rs, "reviewed_at")) {
            Timestamp reviewedAt = rs.getTimestamp("reviewed_at");
            if (reviewedAt != null) {
                request.setReviewedAt(reviewedAt.toLocalDateTime());
            }
        }
        return request;
    }

    private JoinRequestStatus parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return JoinRequestStatus.PENDING;
        }
        try {
            return JoinRequestStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return JoinRequestStatus.PENDING;
        }
    }

    private boolean hasColumn(ResultSet rs, String columnLabel) throws SQLException {
        ResultSetMetaData meta = rs.getMetaData();
        for (int i = 1; i <= meta.getColumnCount(); i++) {
            if (columnLabel.equalsIgnoreCase(meta.getColumnLabel(i))) {
                return true;
            }
        }
        return false;
    }

    private EqubGroup mapGroup(ResultSet rs) throws SQLException {
        EqubGroup group = new EqubGroup();
        group.setId(rs.getLong("id"));
        group.setGroupName(rs.getString("group_name"));
        group.setDescription(rs.getString("description"));
        group.setContributionAmount(rs.getBigDecimal("contribution_amount"));
        group.setMaxMembers(rs.getInt("max_members"));
        group.setCurrentMembers(rs.getInt("current_members"));
        group.setCreatedBy(rs.getLong("created_by"));
        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) {
            group.setCreatedAt(createdAt.toLocalDateTime());
        }
        return group;
    }
}