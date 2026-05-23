package com.digitalequb.dao;

import com.digitalequb.model.GroupCreationRequest;
import com.digitalequb.model.GroupCreationRequestStatus;
import com.digitalequb.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class GroupCreationRequestDAO {

    private static final String INSERT = """
            INSERT INTO group_creation_requests
            (requester_user_id, group_name, description, contribution_amount, max_members,
             application_letter, national_id_file_path, status)
            VALUES (?, ?, ?, ?, ?, ?, ?, 'PENDING')
            """;

    private static final String PENDING_BY_REQUESTER = """
            SELECT 1 FROM group_creation_requests
            WHERE requester_user_id = ? AND status = 'PENDING'
            LIMIT 1
            """;

    private static final String PENDING_BY_GROUP_NAME = """
            SELECT 1 FROM group_creation_requests
            WHERE LOWER(group_name) = LOWER(?) AND status = 'PENDING'
            LIMIT 1
            """;

    private static final String FIND_BY_ID = """
            SELECT gcr.id, gcr.requester_user_id, gcr.group_name, gcr.description,
                   gcr.contribution_amount, gcr.max_members, gcr.application_letter,
                   gcr.national_id_file_path, gcr.status, gcr.admin_review_message,
                   gcr.created_at, gcr.reviewed_at,
                   u.username, CONCAT(u.first_name, ' ', u.last_name) AS requester_full_name
            FROM group_creation_requests gcr
            INNER JOIN users u ON u.id = gcr.requester_user_id
            WHERE gcr.id = ?
            """;

    private static final String MY_REQUESTS = """
            SELECT gcr.id, gcr.requester_user_id, gcr.group_name, gcr.description,
                   gcr.contribution_amount, gcr.max_members, gcr.application_letter,
                   gcr.national_id_file_path, gcr.status, gcr.admin_review_message,
                   gcr.created_at, gcr.reviewed_at,
                   u.username, CONCAT(u.first_name, ' ', u.last_name) AS requester_full_name
            FROM group_creation_requests gcr
            INNER JOIN users u ON u.id = gcr.requester_user_id
            WHERE gcr.requester_user_id = ?
            ORDER BY gcr.created_at DESC
            """;

    private static final String PENDING_ALL = """
            SELECT gcr.id, gcr.requester_user_id, gcr.group_name, gcr.description,
                   gcr.contribution_amount, gcr.max_members, gcr.application_letter,
                   gcr.national_id_file_path, gcr.status, gcr.admin_review_message,
                   gcr.created_at, gcr.reviewed_at,
                   u.username, CONCAT(u.first_name, ' ', u.last_name) AS requester_full_name
            FROM group_creation_requests gcr
            INNER JOIN users u ON u.id = gcr.requester_user_id
            WHERE gcr.status = 'PENDING'
            ORDER BY gcr.created_at DESC
            """;

    private static final String UPDATE_REVIEW = """
            UPDATE group_creation_requests
            SET status = ?, admin_review_message = ?, reviewed_at = NOW()
            WHERE id = ?
            """;

    private static final String GROUP_NAME_EXISTS = """
            SELECT 1 FROM equb_groups WHERE LOWER(group_name) = LOWER(?) LIMIT 1
            """;

    public long insert(GroupCreationRequest request) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {

            ps.setLong(1, request.getRequesterUserId());
            ps.setString(2, request.getGroupName());
            ps.setString(3, request.getDescription());
            ps.setBigDecimal(4, request.getContributionAmount());
            ps.setInt(5, request.getMaxMembers());
            ps.setString(6, request.getApplicationLetter());
            ps.setString(7, request.getNationalIdFilePath());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
                throw new SQLException("Insert group creation request failed.");
            }
        }
    }

    public boolean hasPendingByRequester(long requesterUserId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(PENDING_BY_REQUESTER)) {
            ps.setLong(1, requesterUserId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean hasPendingByGroupName(String groupName) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(PENDING_BY_GROUP_NAME)) {
            ps.setString(1, groupName.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean groupNameExists(String groupName) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(GROUP_NAME_EXISTS)) {
            ps.setString(1, groupName.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public Optional<GroupCreationRequest> findById(long requestId) throws SQLException {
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

    public List<GroupCreationRequest> findMyRequests(long requesterUserId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(MY_REQUESTS)) {
            ps.setLong(1, requesterUserId);
            try (ResultSet rs = ps.executeQuery()) {
                return mapRequests(rs);
            }
        }
    }

    public List<GroupCreationRequest> findPendingAll() throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(PENDING_ALL);
             ResultSet rs = ps.executeQuery()) {
            return mapRequests(rs);
        }
    }

    public void updateReview(long requestId, GroupCreationRequestStatus status, String reviewMessage)
            throws SQLException {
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

    private List<GroupCreationRequest> mapRequests(ResultSet rs) throws SQLException {
        List<GroupCreationRequest> list = new ArrayList<>();
        while (rs.next()) {
            list.add(mapRequest(rs));
        }
        return list;
    }

    private GroupCreationRequest mapRequest(ResultSet rs) throws SQLException {
        GroupCreationRequest request = new GroupCreationRequest();
        request.setId(rs.getLong("id"));
        request.setRequesterUserId(rs.getLong("requester_user_id"));
        request.setGroupName(rs.getString("group_name"));
        request.setDescription(rs.getString("description"));
        request.setContributionAmount(rs.getBigDecimal("contribution_amount"));
        request.setMaxMembers(rs.getInt("max_members"));
        request.setApplicationLetter(rs.getString("application_letter"));
        request.setNationalIdFilePath(rs.getString("national_id_file_path"));
        request.setStatus(GroupCreationRequestStatus.valueOf(rs.getString("status")));
        request.setAdminReviewMessage(rs.getString("admin_review_message"));
        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) {
            request.setCreatedAt(createdAt.toLocalDateTime());
        }
        Timestamp reviewedAt = rs.getTimestamp("reviewed_at");
        if (reviewedAt != null) {
            request.setReviewedAt(reviewedAt.toLocalDateTime());
        }
        request.setRequesterUsername(rs.getString("username"));
        request.setRequesterFullName(rs.getString("requester_full_name"));
        return request;
    }
}
