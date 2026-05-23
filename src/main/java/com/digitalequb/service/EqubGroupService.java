package com.digitalequb.service;

import com.digitalequb.dao.EqubGroupDAO;
import com.digitalequb.model.EqubGroup;
import com.digitalequb.model.GroupMemberRole;
import com.digitalequb.model.GroupMemberView;
import com.digitalequb.model.Role;
import com.digitalequb.model.User;
import com.digitalequb.util.SessionManager;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public class EqubGroupService {

    private final EqubGroupDAO groupDAO = new EqubGroupDAO();

    public boolean isCurrentUserAppAdmin() throws GroupException {
        return isAppAdmin(requireLoggedInUser());
    }

    public boolean canManageGroup(long groupId) throws GroupException {
        User user = requireLoggedInUser();
        try {
            if (isAppAdmin(user)) {
                return true;
            }
            return groupDAO.getMemberRole(groupId, user.getId())
                    .map(role -> role == GroupMemberRole.GROUP_ADMIN)
                    .orElse(false);
        } catch (SQLException e) {
            throw new GroupException("Failed to check permissions.");
        }
    }

    public EqubGroup createGroup(String groupName, String description,
                                 BigDecimal contributionAmount, int maxMembers) throws GroupException {
        User currentUser = requireLoggedInUser();
        if (isAppAdmin(currentUser)) {
            throw new GroupException("Use Group Creation Requests to create new groups.");
        }
        throw new GroupException("Members must submit a Group Creation Request for System Admin approval.");
    }

    public EqubGroup createGroupForRequester(long requesterUserId, String groupName, String description,
                                           BigDecimal contributionAmount, int maxMembers) throws GroupException {
        validateCreateInput(groupName, description, contributionAmount, maxMembers);

        try {
            EqubGroup group = new EqubGroup();
            group.setGroupName(groupName.trim());
            group.setDescription(description != null ? description.trim() : "");
            group.setContributionAmount(contributionAmount);
            group.setMaxMembers(maxMembers);
            group.setCreatedBy(requesterUserId);

            long groupId = groupDAO.insertGroup(group);
            group.setId(groupId);

            groupDAO.addMember(groupId, requesterUserId, GroupMemberRole.GROUP_ADMIN);
            group.setCurrentMembers(1);

            return group;
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("already a member")) {
                throw new GroupException("Requester could not be added to the group.");
            }
            throw new GroupException("Failed to create group. Please try again.");
        }
    }

    public void updateGroup(long groupId, String groupName, String description,
                            BigDecimal contributionAmount, int maxMembers) throws GroupException {
        User currentUser = requireLoggedInUser();
        requireManagePermission(currentUser, groupId);
        validateCreateInput(groupName, description, contributionAmount, maxMembers);

        try {
            EqubGroup group = groupDAO.findById(groupId)
                    .orElseThrow(() -> new GroupException("Group not found."));

            if (maxMembers < group.getCurrentMembers()) {
                throw new GroupException("Max members cannot be less than current members (" + group.getCurrentMembers() + ").");
            }

            group.setGroupName(groupName.trim());
            group.setDescription(description != null ? description.trim() : "");
            group.setContributionAmount(contributionAmount);
            group.setMaxMembers(maxMembers);

            groupDAO.updateGroup(group);
        } catch (SQLException e) {
            throw new GroupException("Failed to update group.");
        }
    }

    public void deleteGroup(long groupId) throws GroupException {
        User currentUser = requireLoggedInUser();
        requireManagePermission(currentUser, groupId);

        try {
            groupDAO.deleteGroup(groupId);
        } catch (SQLException e) {
            throw new GroupException("Failed to delete group.");
        }
    }

    public void removeMember(long groupId, long memberUserId) throws GroupException {
        User currentUser = requireLoggedInUser();
        requireManagePermission(currentUser, groupId);

        try {
            if (!groupDAO.isMember(groupId, memberUserId)) {
                throw new GroupException("User is not a member of this group.");
            }

            GroupMemberRole targetRole = groupDAO.getMemberRole(groupId, memberUserId)
                    .orElseThrow(() -> new GroupException("Member role not found."));

            if (targetRole == GroupMemberRole.GROUP_ADMIN && !isAppAdmin(currentUser)) {
                throw new GroupException("Only App Admin can remove a Group Admin.");
            }

            if (targetRole == GroupMemberRole.GROUP_ADMIN && groupDAO.countGroupAdmins(groupId) <= 1) {
                throw new GroupException("Cannot remove the only Group Admin. Delete the group instead.");
            }

            groupDAO.removeMember(groupId, memberUserId);
        } catch (SQLException e) {
            throw new GroupException("Failed to remove member.");
        }
    }

    public List<EqubGroup> getAllGroups() throws GroupException {
        try {
            return groupDAO.findAll();
        } catch (SQLException e) {
            throw new GroupException("Failed to load groups.");
        }
    }

    public List<EqubGroup> searchGroups(String keyword) throws GroupException {
        if (keyword == null || keyword.isBlank()) {
            return getAllGroups();
        }
        try {
            return groupDAO.search(keyword.trim());
        } catch (SQLException e) {
            throw new GroupException("Failed to search groups.");
        }
    }

//    public void joinGroup(long groupId) throws GroupException {
//        User currentUser = requireLoggedInUser();
//
//        try {
//            if (groupDAO.isMember(groupId, currentUser.getId())) {
//                throw new GroupException("You are already a member of this group.");
//            }
//
//            EqubGroup group = groupDAO.findById(groupId)
//                    .orElseThrow(() -> new GroupException("Group not found."));
//
//            if (group.isFull()) {
//                throw new GroupException("This group is full. Cannot join.");
//            }
//
//            groupDAO.addMember(groupId, currentUser.getId(), GroupMemberRole.MEMBER);
//        } catch (SQLException e) {
//            if (e.getMessage() != null) {
//                if (e.getMessage().contains("already a member")) {
//                    throw new GroupException("You are already a member of this group.");
//                }
//                if (e.getMessage().contains("already full")) {
//                    throw new GroupException("This group is full. Cannot join.");
//                }
//            }
//            throw new GroupException("Failed to join group. Please try again.");
//        }
//    }

    public List<GroupMemberView> getGroupMembers(long groupId) throws GroupException {
        try {
            if (groupDAO.findById(groupId).isEmpty()) {
                throw new GroupException("Group not found.");
            }
            return groupDAO.findMembersByGroupId(groupId);
        } catch (SQLException e) {
            throw new GroupException("Failed to load group members.");
        }
    }

    private void requireManagePermission(User user, long groupId) throws GroupException {
        try {
            if (isAppAdmin(user)) {
                return;
            }
            boolean groupAdmin = groupDAO.getMemberRole(groupId, user.getId())
                    .map(role -> role == GroupMemberRole.GROUP_ADMIN)
                    .orElse(false);
            if (!groupAdmin) {
                throw new GroupException("You do not have permission to manage this group.");
            }
        } catch (SQLException e) {
            throw new GroupException("Failed to check permissions.");
        }
    }

    private boolean isAppAdmin(User user) {
        return user.getRole() == Role.ADMIN;
    }
    public boolean isCurrentUserMember(long groupId) throws GroupException {
        User currentUser = requireLoggedInUser();
        try {
            return groupDAO.isMember(groupId, currentUser.getId());
        } catch (SQLException e) {
            throw new GroupException("Failed to check membership.");
        }
    }

    private User requireLoggedInUser() throws GroupException {
        return SessionManager.getInstance()
                .getCurrentUser()
                .orElseThrow(() -> new GroupException("You must be logged in."));
    }

    private void validateCreateInput(String groupName, String description,
                                     BigDecimal contributionAmount, int maxMembers) throws GroupException {
        if (groupName == null || groupName.isBlank()) {
            throw new GroupException("Group name is required.");
        }
        if (contributionAmount == null || contributionAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new GroupException("Contribution amount must be greater than zero.");
        }
        if (maxMembers < 2) {
            throw new GroupException("Max members must be at least 2.");
        }
    }
}