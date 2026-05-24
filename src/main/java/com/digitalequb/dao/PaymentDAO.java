package com.digitalequb.dao;

import com.digitalequb.model.EqubGroup;
import com.digitalequb.model.Payment;
import com.digitalequb.model.PaymentApprovalStatus;
import com.digitalequb.model.PaymentStatus;
import com.digitalequb.model.UnpaidMemberView;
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

public class PaymentDAO {

    private static final String PAYMENT_SELECT = """
            p.id, p.user_id, p.group_id, p.round_number, p.amount, p.payment_date, p.status,
            p.screenshot_file_path, p.approval_status, p.admin_review_message, p.approved_by, p.approved_at,
            u.username, g.group_name, au.username AS approved_by_username
            """;

    private static final String INSERT = """
            INSERT INTO payments (user_id, group_id, round_number, amount, status,
                                  screenshot_file_path, approval_status)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String APPROVED_PAYMENT_EXISTS = """
            SELECT 1 FROM payments
            WHERE user_id = ? AND group_id = ? AND round_number = ?
              AND approval_status = 'APPROVED'
            LIMIT 1
            """;

    private static final String PENDING_PAYMENT_EXISTS = """
            SELECT 1 FROM payments
            WHERE user_id = ? AND group_id = ? AND round_number = ?
              AND approval_status = 'PENDING'
            LIMIT 1
            """;

    private static final String ANY_PAYMENT_EXISTS = """
            SELECT 1 FROM payments
            WHERE user_id = ? AND group_id = ? AND round_number = ?
            LIMIT 1
            """;

    private static final String HISTORY_BY_USER = """
            SELECT """ + " " + PAYMENT_SELECT + """
            FROM payments p
            INNER JOIN users u ON u.id = p.user_id
            INNER JOIN equb_groups g ON g.id = p.group_id
            LEFT JOIN users au ON au.id = p.approved_by
            WHERE p.user_id = ?
            ORDER BY p.payment_date DESC
            """;

    private static final String HISTORY_BY_GROUP = """
            SELECT """ + " " + PAYMENT_SELECT + """
            FROM payments p
            INNER JOIN users u ON u.id = p.user_id
            INNER JOIN equb_groups g ON g.id = p.group_id
            LEFT JOIN users au ON au.id = p.approved_by
            WHERE p.group_id = ?
            ORDER BY p.payment_date DESC
            """;

    private static final String FIND_BY_ID = """
            SELECT """ + " " + PAYMENT_SELECT + """
            FROM payments p
            INNER JOIN users u ON u.id = p.user_id
            INNER JOIN equb_groups g ON g.id = p.group_id
            LEFT JOIN users au ON au.id = p.approved_by
            WHERE p.id = ?
            """;

    private static final String PENDING_FOR_GROUP_ADMIN = """
            SELECT """ + " " + PAYMENT_SELECT + """
            FROM payments p
            INNER JOIN users u ON u.id = p.user_id
            INNER JOIN equb_groups g ON g.id = p.group_id
            LEFT JOIN users au ON au.id = p.approved_by
            INNER JOIN group_members gm ON gm.group_id = p.group_id
            WHERE p.approval_status = 'PENDING'
              AND gm.user_id = ?
              AND gm.member_role = 'GROUP_ADMIN'
            ORDER BY p.payment_date DESC
            """;

    private static final String PENDING_FOR_APP_ADMIN = """
            SELECT """ + " " + PAYMENT_SELECT + """
            FROM payments p
            INNER JOIN users u ON u.id = p.user_id
            INNER JOIN equb_groups g ON g.id = p.group_id
            LEFT JOIN users au ON au.id = p.approved_by
            WHERE p.approval_status = 'PENDING'
            ORDER BY p.payment_date DESC
            """;

    private static final String UPDATE_APPROVAL = """
            UPDATE payments
            SET status = ?, approval_status = ?, admin_review_message = ?,
                approved_by = ?, approved_at = NOW()
            WHERE id = ?
            """;

    private static final String UNPAID_MEMBERS = """
            SELECT u.id, u.username, u.first_name, u.last_name, u.email
            FROM group_members gm
            INNER JOIN users u ON u.id = gm.user_id
            WHERE gm.group_id = ?
            AND NOT EXISTS (
                SELECT 1 FROM payments p
                WHERE p.user_id = gm.user_id
                  AND p.group_id = gm.group_id
                  AND p.round_number = ?
                  AND p.approval_status = 'APPROVED'
            )
            ORDER BY u.username ASC
            """;

    private static final String GROUPS_FOR_USER = """
            SELECT g.id, g.group_name, g.description, g.contribution_amount, g.max_members,
                   g.current_members, g.created_by, g.created_at
            FROM equb_groups g
            INNER JOIN group_members gm ON gm.group_id = g.id
            WHERE gm.user_id = ?
            ORDER BY g.group_name ASC
            """;

    private static final String IS_MEMBER = """
            SELECT 1 FROM group_members WHERE group_id = ? AND user_id = ? LIMIT 1
            """;

    private static final String IS_GROUP_ADMIN = """
            SELECT 1 FROM group_members
            WHERE group_id = ? AND user_id = ? AND member_role = 'GROUP_ADMIN'
            LIMIT 1
            """;

    public long insert(Payment payment) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {

            ps.setLong(1, payment.getUserId());
            ps.setLong(2, payment.getGroupId());
            ps.setInt(3, payment.getRoundNumber());
            ps.setBigDecimal(4, payment.getAmount());
            ps.setString(5, payment.getStatus().name());
            ps.setString(6, payment.getScreenshotFilePath());
            ps.setString(7, payment.getApprovalStatus().name());

            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
                throw new SQLException("Insert payment failed, no ID obtained.");
            }
        }
    }

    public boolean hasApprovedPayment(long userId, long groupId, int roundNumber) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(APPROVED_PAYMENT_EXISTS)) {
            ps.setLong(1, userId);
            ps.setLong(2, groupId);
            ps.setInt(3, roundNumber);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean hasPendingPayment(long userId, long groupId, int roundNumber) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(PENDING_PAYMENT_EXISTS)) {
            ps.setLong(1, userId);
            ps.setLong(2, groupId);
            ps.setInt(3, roundNumber);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean hasAnyPayment(long userId, long groupId, int roundNumber) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(ANY_PAYMENT_EXISTS)) {
            ps.setLong(1, userId);
            ps.setLong(2, groupId);
            ps.setInt(3, roundNumber);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public Optional<Payment> findById(long paymentId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(FIND_BY_ID)) {
            ps.setLong(1, paymentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapPayment(rs));
                }
                return Optional.empty();
            }
        }
    }

    public void updateApproval(Payment payment) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(UPDATE_APPROVAL)) {
            ps.setString(1, payment.getStatus().name());
            ps.setString(2, payment.getApprovalStatus().name());
            if (payment.getAdminReviewMessage() == null || payment.getAdminReviewMessage().isBlank()) {
                ps.setNull(3, Types.VARCHAR);
            } else {
                ps.setString(3, payment.getAdminReviewMessage().trim());
            }
            if (payment.getApprovedBy() == null) {
                ps.setNull(4, Types.BIGINT);
            } else {
                ps.setLong(4, payment.getApprovedBy());
            }
            ps.setLong(5, payment.getId());
            ps.executeUpdate();
        }
    }

    public List<Payment> findHistoryByUserId(long userId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(HISTORY_BY_USER)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return mapPayments(rs);
            }
        }
    }

    public List<Payment> findHistoryByGroupId(long groupId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(HISTORY_BY_GROUP)) {
            ps.setLong(1, groupId);
            try (ResultSet rs = ps.executeQuery()) {
                return mapPayments(rs);
            }
        }
    }

    public List<Payment> findPendingForGroupAdmin(long adminUserId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(PENDING_FOR_GROUP_ADMIN)) {
            ps.setLong(1, adminUserId);
            try (ResultSet rs = ps.executeQuery()) {
                return mapPayments(rs);
            }
        }
    }

    public List<Payment> findPendingForAppAdmin() throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(PENDING_FOR_APP_ADMIN);
             ResultSet rs = ps.executeQuery()) {
            return mapPayments(rs);
        }
    }

    public List<UnpaidMemberView> findUnpaidMembers(long groupId, int roundNumber) throws SQLException {
        List<UnpaidMemberView> unpaid = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(UNPAID_MEMBERS)) {
            ps.setLong(1, groupId);
            ps.setInt(2, roundNumber);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    UnpaidMemberView member = new UnpaidMemberView();
                    member.setUserId(rs.getLong("id"));
                    member.setUsername(rs.getString("username"));
                    member.setFirstName(rs.getString("first_name"));
                    member.setLastName(rs.getString("last_name"));
                    member.setEmail(rs.getString("email"));
                    unpaid.add(member);
                }
            }
        }
        return unpaid;
    }

    public List<EqubGroup> findGroupsForUser(long userId) throws SQLException {
        List<EqubGroup> groups = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(GROUPS_FOR_USER)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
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
                    groups.add(group);
                }
            }
        }
        return groups;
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

    public boolean isGroupAdmin(long groupId, long userId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(IS_GROUP_ADMIN)) {
            ps.setLong(1, groupId);
            ps.setLong(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private List<Payment> mapPayments(ResultSet rs) throws SQLException {
        List<Payment> payments = new ArrayList<>();
        while (rs.next()) {
            payments.add(mapPayment(rs));
        }
        return payments;
    }

    private Payment mapPayment(ResultSet rs) throws SQLException {
        Payment payment = new Payment();
        payment.setId(rs.getLong("id"));
        payment.setUserId(rs.getLong("user_id"));
        payment.setGroupId(rs.getLong("group_id"));
        payment.setRoundNumber(rs.getInt("round_number"));
        payment.setAmount(rs.getBigDecimal("amount"));
        payment.setStatus(PaymentStatus.valueOf(rs.getString("status")));
        payment.setScreenshotFilePath(rs.getString("screenshot_file_path"));
        payment.setApprovalStatus(PaymentApprovalStatus.valueOf(rs.getString("approval_status")));
        payment.setAdminReviewMessage(rs.getString("admin_review_message"));
        long approvedBy = rs.getLong("approved_by");
        if (!rs.wasNull()) {
            payment.setApprovedBy(approvedBy);
        }
        Timestamp approvedAt = rs.getTimestamp("approved_at");
        if (approvedAt != null) {
            payment.setApprovedAt(approvedAt.toLocalDateTime());
        }
        Timestamp paymentDate = rs.getTimestamp("payment_date");
        if (paymentDate != null) {
            payment.setPaymentDate(paymentDate.toLocalDateTime());
        }
        payment.setUsername(rs.getString("username"));
        payment.setGroupName(rs.getString("group_name"));
        payment.setApprovedByUsername(rs.getString("approved_by_username"));
        return payment;
    }
}
