package com.digitalequb.service;

import com.digitalequb.dao.GroupCreationRequestDAO;
import com.digitalequb.model.EqubGroup;
import com.digitalequb.model.GroupCreationRequest;
import com.digitalequb.model.GroupCreationRequestStatus;
import com.digitalequb.model.Role;
import com.digitalequb.model.User;
import com.digitalequb.util.SessionManager;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public class GroupCreationRequestService {

    private final GroupCreationRequestDAO requestDAO = new GroupCreationRequestDAO();
    private final EqubGroupService groupService = new EqubGroupService();

    public void submitRequest(String groupName, String description, BigDecimal contributionAmount,
                              int maxMembers, String applicationLetter, String nationalIdFilePath)
            throws GroupCreationRequestException {
        User currentUser = requireLoggedInUser();

        if (currentUser.getRole() == Role.ADMIN) {
            throw new GroupCreationRequestException("System admins create groups via approval workflow only.");
        }

        validateSubmission(groupName, contributionAmount, maxMembers, applicationLetter, nationalIdFilePath);

        try {
            if (requestDAO.hasPendingByRequester(currentUser.getId())) {
                throw new GroupCreationRequestException("You already have a pending group creation request.");
            }
            if (requestDAO.hasPendingByGroupName(groupName)) {
                throw new GroupCreationRequestException("A pending request already exists for this group name.");
            }
            if (requestDAO.groupNameExists(groupName)) {
                throw new GroupCreationRequestException("A group with this name already exists.");
            }

            GroupCreationRequest request = new GroupCreationRequest();
            request.setRequesterUserId(currentUser.getId());
            request.setGroupName(groupName.trim());
            request.setDescription(description != null ? description.trim() : "");
            request.setContributionAmount(contributionAmount);
            request.setMaxMembers(maxMembers);
            request.setApplicationLetter(applicationLetter.trim());
            request.setNationalIdFilePath(nationalIdFilePath);

            requestDAO.insert(request);
        } catch (SQLException e) {
            throw mapSqlException("Failed to submit group creation request", e);
        }
    }

    public void approveRequest(long requestId, String reviewMessage) throws GroupCreationRequestException {
        requireAppAdmin();

        try {
            GroupCreationRequest request = requestDAO.findById(requestId)
                    .orElseThrow(() -> new GroupCreationRequestException("Request not found."));

            if (request.getStatus() != GroupCreationRequestStatus.PENDING) {
                throw new GroupCreationRequestException("Only pending requests can be approved.");
            }

            if (requestDAO.groupNameExists(request.getGroupName())) {
                throw new GroupCreationRequestException("A group with this name already exists.");
            }

            groupService.createGroupForRequester(
                    request.getRequesterUserId(),
                    request.getGroupName(),
                    request.getDescription(),
                    request.getContributionAmount(),
                    request.getMaxMembers()
            );

            requestDAO.updateReview(requestId, GroupCreationRequestStatus.APPROVED, reviewMessage);
        } catch (GroupException e) {
            throw new GroupCreationRequestException(e.getMessage());
        } catch (SQLException e) {
            throw mapSqlException("Failed to approve group creation request", e);
        }
    }

    public void rejectRequest(long requestId, String reviewMessage) throws GroupCreationRequestException {
        requireAppAdmin();

        try {
            GroupCreationRequest request = requestDAO.findById(requestId)
                    .orElseThrow(() -> new GroupCreationRequestException("Request not found."));

            if (request.getStatus() != GroupCreationRequestStatus.PENDING) {
                throw new GroupCreationRequestException("Only pending requests can be rejected.");
            }

            requestDAO.updateReview(requestId, GroupCreationRequestStatus.REJECTED, reviewMessage);
        } catch (SQLException e) {
            throw mapSqlException("Failed to reject group creation request", e);
        }
    }

    public List<GroupCreationRequest> getMyRequests() throws GroupCreationRequestException {
        try {
            return requestDAO.findMyRequests(requireLoggedInUser().getId());
        } catch (SQLException e) {
            throw mapSqlException("Failed to load your requests", e);
        }
    }

    public List<GroupCreationRequest> getPendingForAdmin() throws GroupCreationRequestException {
        requireAppAdmin();
        try {
            return requestDAO.findPendingAll();
        } catch (SQLException e) {
            throw mapSqlException("Failed to load pending requests", e);
        }
    }

    public boolean isAppAdmin() throws GroupCreationRequestException {
        return requireLoggedInUser().getRole() == Role.ADMIN;
    }

    private void validateSubmission(String groupName, BigDecimal contributionAmount, int maxMembers,
                                    String applicationLetter, String nationalIdFilePath)
            throws GroupCreationRequestException {
        if (groupName == null || groupName.isBlank()) {
            throw new GroupCreationRequestException("Group name is required.");
        }
        if (applicationLetter == null || applicationLetter.isBlank()) {
            throw new GroupCreationRequestException("Application letter is required.");
        }
        if (nationalIdFilePath == null || nationalIdFilePath.isBlank()) {
            throw new GroupCreationRequestException("National ID file is required.");
        }
        if (contributionAmount == null || contributionAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new GroupCreationRequestException("Contribution amount must be greater than zero.");
        }
        if (maxMembers < 2) {
            throw new GroupCreationRequestException("Max members must be at least 2.");
        }
    }

    private void requireAppAdmin() throws GroupCreationRequestException {
        if (requireLoggedInUser().getRole() != Role.ADMIN) {
            throw new GroupCreationRequestException("Only System Admin can review group creation requests.");
        }
    }

    private User requireLoggedInUser() throws GroupCreationRequestException {
        return SessionManager.getInstance().getCurrentUser()
                .orElseThrow(() -> new GroupCreationRequestException("You must be logged in."));
    }

    private GroupCreationRequestException mapSqlException(String action, SQLException e) {
        String detail = e.getMessage() != null ? e.getMessage() : "Unknown database error";
        if (detail.contains("group_creation_requests") && detail.contains("doesn't exist")) {
            return new GroupCreationRequestException(
                    "Database not updated. In phpMyAdmin run: database/apply_missing_tables.sql");
        }
        return new GroupCreationRequestException(action + ": " + detail);
    }
}
