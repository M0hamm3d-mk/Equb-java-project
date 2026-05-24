package com.digitalequb.service;

import com.digitalequb.dao.EqubGroupDAO;
import com.digitalequb.dao.JoinRequestDAO;
import com.digitalequb.model.EqubGroup;
import com.digitalequb.model.GroupMemberRole;
import com.digitalequb.model.JoinRequest;
import com.digitalequb.model.JoinRequestStatus;
import com.digitalequb.model.Notification;
import com.digitalequb.model.Role;
import com.digitalequb.model.User;
import com.digitalequb.util.SessionManager;

import java.sql.SQLException;
import java.util.List;

public class JoinRequestService {

    private final JoinRequestDAO requestDAO = new JoinRequestDAO();
    private final EqubGroupDAO groupDAO = new EqubGroupDAO();

    public void sendJoinRequest(long groupId, String nationalIdFilePath) throws JoinRequestException {
        User currentUser = requireLoggedInUser();

        if (nationalIdFilePath == null || nationalIdFilePath.isBlank()) {
            throw new JoinRequestException("National ID file is required.");
        }

        try {
            if (requestDAO.isMember(groupId, currentUser.getId())) {
                throw new JoinRequestException("You are already a member of this group.");
            }
            if (requestDAO.hasPendingRequest(currentUser.getId(), groupId)) {
                throw new JoinRequestException("You already have a pending request for this group.");
            }

            EqubGroup group = requestDAO.findGroupById(groupId)
                    .orElseThrow(() -> new JoinRequestException("Group not found."));

            if (group.isFull()) {
                throw new JoinRequestException("This group is full.");
            }

            requestDAO.insertRequest(currentUser.getId(), groupId, nationalIdFilePath);
            String message = currentUser.getUsername() + " requested to join \"" + group.getGroupName() + "\".";
            notifyGroupAdmins(groupId, message);
        } catch (SQLException e) {
            throw new JoinRequestException("Failed to send join request.");
        }
    }

    public void approveRequest(long requestId, String reviewMessage) throws JoinRequestException {
        User currentUser = requireLoggedInUser();

        try {
            JoinRequest request = requestDAO.findById(requestId)
                    .orElseThrow(() -> new JoinRequestException("Join request not found."));

            if (request.getStatus() != JoinRequestStatus.PENDING) {
                throw new JoinRequestException("Only pending requests can be approved.");
            }

            requireManagePermission(currentUser, request.getGroupId());

            if (requestDAO.isMember(request.getGroupId(), request.getUserId())) {
                requestDAO.updateReview(requestId, JoinRequestStatus.APPROVED, reviewMessage);
                throw new JoinRequestException("User is already a member.");
            }

            EqubGroup group = requestDAO.findGroupById(request.getGroupId())
                    .orElseThrow(() -> new JoinRequestException("Group not found."));

            if (group.isFull()) {
                throw new JoinRequestException("Group is full. Cannot approve.");
            }

            groupDAO.addMember(request.getGroupId(), request.getUserId(), GroupMemberRole.MEMBER);
            requestDAO.updateReview(requestId, JoinRequestStatus.APPROVED, reviewMessage);
            String approvalNote = reviewMessage != null && !reviewMessage.isBlank()
                    ? " Note: " + reviewMessage.trim() : "";
            requestDAO.insertNotification(request.getUserId(),
                    "Your request to join \"" + request.getGroupName() + "\" was approved." + approvalNote);
        } catch (SQLException e) {
            throw new JoinRequestException("Failed to approve request.");
        }
    }

    public void rejectRequest(long requestId, String reviewMessage) throws JoinRequestException {
        User currentUser = requireLoggedInUser();

        try {
            JoinRequest request = requestDAO.findById(requestId)
                    .orElseThrow(() -> new JoinRequestException("Join request not found."));

            if (request.getStatus() != JoinRequestStatus.PENDING) {
                throw new JoinRequestException("Only pending requests can be rejected.");
            }

            requireManagePermission(currentUser, request.getGroupId());
            requestDAO.updateReview(requestId, JoinRequestStatus.REJECTED, reviewMessage);
            String rejectionNote = reviewMessage != null && !reviewMessage.isBlank()
                    ? " Reason: " + reviewMessage.trim() : "";
            requestDAO.insertNotification(request.getUserId(),
                    "Your request to join \"" + request.getGroupName() + "\" was rejected." + rejectionNote);
        } catch (SQLException e) {
            throw new JoinRequestException("Failed to reject request.");
        }
    }

    public List<JoinRequest> getMyRequests() throws JoinRequestException {
        try {
            return requestDAO.findMyRequests(requireLoggedInUser().getId());
        } catch (SQLException e) {
            throw mapSqlException("Could not load your join requests", e);
        }
    }

    public List<JoinRequest> getPendingRequestsForAdmin() throws JoinRequestException {
        User user = requireLoggedInUser();
        try {
            if (isAppAdmin(user)) {
                return requestDAO.findPendingForAppAdmin();
            }
            return requestDAO.findPendingForGroupAdmin(user.getId());
        } catch (SQLException e) {
            throw mapSqlException("Could not load pending join requests", e);
        }
    }

    public List<EqubGroup> getGroupsAvailableToJoin() throws JoinRequestException {
        try {
            return requestDAO.findGroupsNotMember(requireLoggedInUser().getId());
        } catch (SQLException e) {
            throw mapSqlException("Could not load groups", e);
        }
    }

    public List<Notification> getMyNotifications() throws JoinRequestException {
        try {
            return requestDAO.findNotifications(requireLoggedInUser().getId());
        } catch (SQLException e) {
            throw mapSqlException("Could not load notifications", e);
        }
    }

    public int getUnreadNotificationCount() throws JoinRequestException {
        try {
            return requestDAO.countUnreadNotifications(requireLoggedInUser().getId());
        } catch (SQLException e) {
            throw mapSqlException("Could not count notifications", e);
        }
    }

    public void markNotificationsRead() throws JoinRequestException {
        try {
            requestDAO.markAllNotificationsRead(requireLoggedInUser().getId());
        } catch (SQLException e) {
            throw new JoinRequestException("Failed to mark notifications read.");
        }
    }

    public boolean canManageJoinRequests() throws JoinRequestException {
        User user = requireLoggedInUser();
        try {
            return isAppAdmin(user) || requestDAO.isGroupAdminAnywhere(user.getId());
        } catch (SQLException e) {
            throw new JoinRequestException("Failed to check permissions.");
        }
    }

    private void notifyGroupAdmins(long groupId, String message) throws SQLException {
        for (Long adminId : requestDAO.findGroupAdminUserIds(groupId)) {
            requestDAO.insertNotification(adminId, message);
        }
    }

    private void requireManagePermission(User user, long groupId) throws JoinRequestException, SQLException {
        if (isAppAdmin(user)) {
            return;
        }
        boolean groupAdmin = groupDAO.getMemberRole(groupId, user.getId())
                .map(r -> r == GroupMemberRole.GROUP_ADMIN)
                .orElse(false);
        if (!groupAdmin) {
            throw new JoinRequestException("Only App Admin or Group Admin can approve/reject.");
        }
    }

    private boolean isAppAdmin(User user) {
        return user.getRole() == Role.ADMIN;
    }

    private User requireLoggedInUser() throws JoinRequestException {
        return SessionManager.getInstance().getCurrentUser()
                .orElseThrow(() -> new JoinRequestException("You must be logged in."));
    }

    private JoinRequestException mapSqlException(String action, SQLException e) {
        String detail = e.getMessage() != null ? e.getMessage() : "Unknown database error";
        if (detail.contains("national_id_file_path") && detail.contains("Unknown column")) {
            return new JoinRequestException(
                    "Database needs an update. Run database/apply_missing_tables.sql in phpMyAdmin.");
        }
        return new JoinRequestException(action + ". " + detail);
    }
}