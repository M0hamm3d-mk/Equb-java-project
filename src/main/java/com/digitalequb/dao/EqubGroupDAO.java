package com.digitalequb.dao;

import com.digitalequb.model.EqubGroup;
import com.digitalequb.model.GroupMemberRole;
import com.digitalequb.model.GroupMemberView;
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

public class EqubGroupDAO {

    private static final String INSERT_GROUP = """
            INSERT INTO equb_groups (group_name, description, contribution_amount, max_members, current_members, created_by)
            VALUES (?, ?, ?, ?, 0, ?)
            """;

    private static final String UPDATE_GROUP = """
            UPDATE equb_groups
            SET group_name = ?, description = ?, contribution_amount = ?, max_members = ?
            WHERE id = ?
            """;

    private static final String DELETE_GROUP = """
            DELETE FROM equb_groups WHERE id = ?
            """;

    private static final String SELECT_ALL = """
            SELECT id, group_name, description, contribution_amount, max_members, current_members, created_by, created_at
            FROM equb_groups
            ORDER BY created_at DESC
            """;

    private static final String SEARCH = """
            SELECT id, group_name, description, contribution_amount, max_members, current_members, created_by, created_at
            FROM equb_groups
            WHERE group_name LIKE ? OR description LIKE ?
            ORDER BY created_at DESC
            """;

    private static final String FIND_BY_ID = """
            SELECT id, group_name, description, contribution_amount, max_members, current_members, created_by, created_at
            FROM equb_groups
            WHERE id = ?
            """;

    private static final String INSERT_MEMBER = """
            INSERT INTO group_members (group_id, user_id, member_role)
            VALUES (?, ?, ?)
            """;

    private static final String DELETE_MEMBER = """
            DELETE FROM group_members WHERE group_id = ? AND user_id = ?
            """;

    private static final String MEMBER_EXISTS = """
            SELECT 1 FROM group_members WHERE group_id = ? AND user_id = ? LIMIT 1
            """;

    private static final String GET_MEMBER_ROLE = """
            SELECT member_role FROM group_members WHERE group_id = ? AND user_id = ? LIMIT 1
            """;

    private static final String COUNT_GROUP_ADMINS = """
            SELECT COUNT(*) FROM group_members WHERE group_id = ? AND member_role = 'GROUP_ADMIN'
            """;

    private static final String INCREMENT_MEMBERS = """
            UPDATE equb_groups SET current_members = current_members + 1 WHERE id = ?
            """;

    private static final String DECREMENT_MEMBERS = """
            UPDATE equb_groups SET current_members = current_members - 1 WHERE id = ? AND current_members > 0
            """;

    private static final String SELECT_MEMBERS = """
            SELECT u.id, u.username, u.first_name, u.last_name, u.email, gm.joined_at, gm.member_role
            FROM group_members gm
            INNER JOIN users u ON u.id = gm.user_id
            WHERE gm.group_id = ?
            ORDER BY gm.joined_at ASC
            """;

    public long insertGroup(EqubGroup group) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT_GROUP, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, group.getGroupName());
            ps.setString(2, group.getDescription());
            ps.setBigDecimal(3, group.getContributionAmount());
            ps.setInt(4, group.getMaxMembers());
            ps.setLong(5, group.getCreatedBy());

            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
                throw new SQLException("Insert group failed, no ID obtained.");
            }
        }
    }

    public void updateGroup(EqubGroup group) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(UPDATE_GROUP)) {

            ps.setString(1, group.getGroupName());
            ps.setString(2, group.getDescription());
            ps.setBigDecimal(3, group.getContributionAmount());
            ps.setInt(4, group.getMaxMembers());
            ps.setLong(5, group.getId());

            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new SQLException("Group not found.");
            }
        }
    }

    public void deleteGroup(long groupId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(DELETE_GROUP)) {

            ps.setLong(1, groupId);
            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new SQLException("Group not found.");
            }
        }
    }

    public void addMember(long groupId, long userId, GroupMemberRole role) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (isMember(conn, groupId, userId)) {
                    throw new SQLException("User is already a member of this group.");
                }

                Optional<EqubGroup> groupOpt = findById(conn, groupId);
                if (groupOpt.isEmpty()) {
                    throw new SQLException("Group not found.");
                }

                EqubGroup group = groupOpt.get();
                if (group.getCurrentMembers() >= group.getMaxMembers()) {
                    throw new SQLException("Group is already full.");
                }

                try (PreparedStatement insertMember = conn.prepareStatement(INSERT_MEMBER)) {
                    insertMember.setLong(1, groupId);
                    insertMember.setLong(2, userId);
                    insertMember.setString(3, role.name());
                    insertMember.executeUpdate();
                }

                try (PreparedStatement increment = conn.prepareStatement(INCREMENT_MEMBERS)) {
                    increment.setLong(1, groupId);
                    increment.executeUpdate();
                }

                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public void removeMember(long groupId, long userId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (!isMember(conn, groupId, userId)) {
                    throw new SQLException("User is not a member of this group.");
                }

                try (PreparedStatement deleteMember = conn.prepareStatement(DELETE_MEMBER)) {
                    deleteMember.setLong(1, groupId);
                    deleteMember.setLong(2, userId);
                    deleteMember.executeUpdate();
                }

                try (PreparedStatement decrement = conn.prepareStatement(DECREMENT_MEMBERS)) {
                    decrement.setLong(1, groupId);
                    decrement.executeUpdate();
                }

                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public List<EqubGroup> findAll() throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_ALL);
             ResultSet rs = ps.executeQuery()) {
            return mapGroups(rs);
        }
    }

    public List<EqubGroup> search(String keyword) throws SQLException {
        String pattern = "%" + keyword.trim() + "%";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SEARCH)) {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            try (ResultSet rs = ps.executeQuery()) {
                return mapGroups(rs);
            }
        }
    }

    public Optional<EqubGroup> findById(long groupId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            return findById(conn, groupId);
        }
    }

    public boolean isMember(long groupId, long userId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            return isMember(conn, groupId, userId);
        }
    }

    public Optional<GroupMemberRole> getMemberRole(long groupId, long userId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(GET_MEMBER_ROLE)) {
            ps.setLong(1, groupId);
            ps.setLong(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(GroupMemberRole.valueOf(rs.getString("member_role")));
                }
                return Optional.empty();
            }
        }
    }

    public int countGroupAdmins(long groupId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(COUNT_GROUP_ADMINS)) {
            ps.setLong(1, groupId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
                return 0;
            }
        }
    }

    public List<GroupMemberView> findMembersByGroupId(long groupId) throws SQLException {
        List<GroupMemberView> members = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_MEMBERS)) {
            ps.setLong(1, groupId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    GroupMemberView member = new GroupMemberView();
                    member.setUserId(rs.getLong("id"));
                    member.setUsername(rs.getString("username"));
                    member.setFirstName(rs.getString("first_name"));
                    member.setLastName(rs.getString("last_name"));
                    member.setEmail(rs.getString("email"));
                    Timestamp joinedAt = rs.getTimestamp("joined_at");
                    if (joinedAt != null) {
                        member.setJoinedAt(joinedAt.toLocalDateTime());
                    }
                    member.setMemberRole(GroupMemberRole.valueOf(rs.getString("member_role")));
                    members.add(member);
                }
            }
        }
        return members;
    }

    private boolean isMember(Connection conn, long groupId, long userId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(MEMBER_EXISTS)) {
            ps.setLong(1, groupId);
            ps.setLong(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private Optional<EqubGroup> findById(Connection conn, long groupId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(FIND_BY_ID)) {
            ps.setLong(1, groupId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapGroup(rs));
                }
                return Optional.empty();
            }
        }
    }

    private List<EqubGroup> mapGroups(ResultSet rs) throws SQLException {
        List<EqubGroup> groups = new ArrayList<>();
        while (rs.next()) {
            groups.add(mapGroup(rs));
        }
        return groups;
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