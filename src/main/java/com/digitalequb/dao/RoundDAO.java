package com.digitalequb.dao;

import com.digitalequb.model.EqubGroup;
import com.digitalequb.model.Round;
import com.digitalequb.model.UnpaidMemberView;
import com.digitalequb.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class RoundDAO {

    private static final String INSERT_ROUND = """
            INSERT INTO equb_rounds (group_id, round_number, winner_user_id)
            VALUES (?, ?, NULL)
            """;

    private static final String UPDATE_WINNER = """
            UPDATE equb_rounds SET winner_user_id = ? WHERE group_id = ? AND round_number = ?
            """;

    private static final String ROUND_EXISTS = """
            SELECT 1 FROM equb_rounds WHERE group_id = ? AND round_number = ? LIMIT 1
            """;

    private static final String MAX_ROUND_NUMBER = """
            SELECT COALESCE(MAX(round_number), 0) FROM equb_rounds WHERE group_id = ?
            """;

    private static final String COUNT_COMPLETED = """
            SELECT COUNT(*) FROM equb_rounds WHERE group_id = ? AND winner_user_id IS NOT NULL
            """;

    private static final String ROUNDS_BY_GROUP = """
            SELECT r.id, r.group_id, r.round_number, r.winner_user_id, r.round_date,
                   g.group_name, u.username,
                   CONCAT(u.first_name, ' ', u.last_name) AS winner_full_name
            FROM equb_rounds r
            INNER JOIN equb_groups g ON g.id = r.group_id
            LEFT JOIN users u ON u.id = r.winner_user_id
            WHERE r.group_id = ?
            ORDER BY r.round_number ASC
            """;

    private static final String ROUND_BY_GROUP_AND_NUMBER = """
            SELECT r.id, r.group_id, r.round_number, r.winner_user_id, r.round_date,
                   g.group_name, u.username,
                   CONCAT(u.first_name, ' ', u.last_name) AS winner_full_name
            FROM equb_rounds r
            INNER JOIN equb_groups g ON g.id = r.group_id
            LEFT JOIN users u ON u.id = r.winner_user_id
            WHERE r.group_id = ? AND r.round_number = ?
            """;

    private static final String ELIGIBLE_WINNERS = """
            SELECT u.id, u.username, u.first_name, u.last_name, u.email
            FROM group_members gm
            INNER JOIN users u ON u.id = gm.user_id
            WHERE gm.group_id = ?
            AND EXISTS (
                SELECT 1 FROM payments p
                WHERE p.user_id = gm.user_id
                  AND p.group_id = gm.group_id
                  AND p.round_number = ?
                  AND p.approval_status = 'APPROVED'
            )
            AND gm.user_id NOT IN (
                SELECT winner_user_id FROM equb_rounds
                WHERE group_id = ? AND winner_user_id IS NOT NULL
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

    private static final String FIND_GROUP = """
            SELECT id, group_name, description, contribution_amount, max_members,
                   current_members, created_by, created_at
            FROM equb_groups WHERE id = ?
            """;

    private static final String IS_MEMBER = """
            SELECT 1 FROM group_members WHERE group_id = ? AND user_id = ? LIMIT 1
            """;

    private static final String GET_MEMBER_ROLE = """
            SELECT member_role FROM group_members WHERE group_id = ? AND user_id = ? LIMIT 1
            """;

    public long insertRound(long groupId, int roundNumber) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT_ROUND, Statement.RETURN_GENERATED_KEYS)) {

            ps.setLong(1, groupId);
            ps.setInt(2, roundNumber);
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
                throw new SQLException("Insert round failed, no ID obtained.");
            }
        }
    }

    public void setWinner(long groupId, int roundNumber, long winnerUserId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(UPDATE_WINNER)) {

            ps.setLong(1, winnerUserId);
            ps.setLong(2, groupId);
            ps.setInt(3, roundNumber);

            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new SQLException("Round not found.");
            }
        }
    }

    public boolean roundExists(long groupId, int roundNumber) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(ROUND_EXISTS)) {
            ps.setLong(1, groupId);
            ps.setInt(2, roundNumber);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public int getMaxRoundNumber(long groupId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(MAX_ROUND_NUMBER)) {
            ps.setLong(1, groupId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
                return 0;
            }
        }
    }

    public int countCompletedRounds(long groupId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(COUNT_COMPLETED)) {
            ps.setLong(1, groupId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
                return 0;
            }
        }
    }

    public List<Round> findRoundsByGroupId(long groupId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(ROUNDS_BY_GROUP)) {
            ps.setLong(1, groupId);
            try (ResultSet rs = ps.executeQuery()) {
                return mapRounds(rs);
            }
        }
    }

    public Optional<Round> findRound(long groupId, int roundNumber) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(ROUND_BY_GROUP_AND_NUMBER)) {
            ps.setLong(1, groupId);
            ps.setInt(2, roundNumber);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRound(rs));
                }
                return Optional.empty();
            }
        }
    }

    public List<UnpaidMemberView> findEligibleWinners(long groupId, int roundNumber) throws SQLException {
        List<UnpaidMemberView> eligible = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(ELIGIBLE_WINNERS)) {
            ps.setLong(1, groupId);
            ps.setInt(2, roundNumber);
            ps.setLong(3, groupId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    UnpaidMemberView member = new UnpaidMemberView();
                    member.setUserId(rs.getLong("id"));
                    member.setUsername(rs.getString("username"));
                    member.setFirstName(rs.getString("first_name"));
                    member.setLastName(rs.getString("last_name"));
                    member.setEmail(rs.getString("email"));
                    eligible.add(member);
                }
            }
        }
        return eligible;
    }

    public List<EqubGroup> findGroupsForUser(long userId) throws SQLException {
        List<EqubGroup> groups = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(GROUPS_FOR_USER)) {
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

    public Optional<String> getMemberRole(long groupId, long userId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(GET_MEMBER_ROLE)) {
            ps.setLong(1, groupId);
            ps.setLong(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(rs.getString("member_role"));
                }
                return Optional.empty();
            }
        }
    }

    private List<Round> mapRounds(ResultSet rs) throws SQLException {
        List<Round> rounds = new ArrayList<>();
        while (rs.next()) {
            rounds.add(mapRound(rs));
        }
        return rounds;
    }

    private Round mapRound(ResultSet rs) throws SQLException {
        Round round = new Round();
        round.setId(rs.getLong("id"));
        round.setGroupId(rs.getLong("group_id"));
        round.setRoundNumber(rs.getInt("round_number"));

        long winnerId = rs.getLong("winner_user_id");
        if (!rs.wasNull()) {
            round.setWinnerUserId(winnerId);
        }

        Timestamp roundDate = rs.getTimestamp("round_date");
        if (roundDate != null) {
            round.setRoundDate(roundDate.toLocalDateTime());
        }

        round.setGroupName(rs.getString("group_name"));
        round.setWinnerUsername(rs.getString("username"));
        round.setWinnerFullName(rs.getString("winner_full_name"));
        return round;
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