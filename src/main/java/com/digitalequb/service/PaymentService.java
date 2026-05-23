package com.digitalequb.service;

import com.digitalequb.dao.EqubGroupDAO;
import com.digitalequb.dao.PaymentDAO;
import com.digitalequb.model.EqubGroup;
import com.digitalequb.model.Payment;
import com.digitalequb.model.PaymentApprovalStatus;
import com.digitalequb.model.PaymentStatus;
import com.digitalequb.model.Role;
import com.digitalequb.model.UnpaidMemberView;
import com.digitalequb.model.User;
import com.digitalequb.util.SessionManager;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public class PaymentService {

    private final PaymentDAO paymentDAO = new PaymentDAO();
    private final EqubGroupDAO groupDAO = new EqubGroupDAO();

    public Payment submitPaymentProof(long groupId, int roundNumber, BigDecimal amount,
                                      String screenshotFilePath) throws PaymentException {
        User currentUser = requireLoggedInUser();

        if (roundNumber < 1) {
            throw new PaymentException("Round number must be at least 1.");
        }
        if (screenshotFilePath == null || screenshotFilePath.isBlank()) {
            throw new PaymentException("Payment screenshot is required.");
        }

        try {
            if (!paymentDAO.isMember(groupId, currentUser.getId())) {
                throw new PaymentException("You must be a member of this group to submit payment.");
            }

            EqubGroup group = groupDAO.findById(groupId)
                    .orElseThrow(() -> new PaymentException("Group not found."));

            validatePaymentAmount(amount, group.getContributionAmount());

            if (paymentDAO.hasApprovedPayment(currentUser.getId(), groupId, roundNumber)) {
                throw new PaymentException("You already have an approved payment for round " + roundNumber + ".");
            }
            if (paymentDAO.hasPendingPayment(currentUser.getId(), groupId, roundNumber)) {
                throw new PaymentException("You already have a pending payment for round " + roundNumber + ".");
            }
            if (paymentDAO.hasAnyPayment(currentUser.getId(), groupId, roundNumber)) {
                throw new PaymentException("A payment record already exists for this round.");
            }

            Payment payment = new Payment();
            payment.setUserId(currentUser.getId());
            payment.setGroupId(groupId);
            payment.setRoundNumber(roundNumber);
            payment.setAmount(amount);
            payment.setStatus(PaymentStatus.PENDING);
            payment.setScreenshotFilePath(screenshotFilePath);
            payment.setApprovalStatus(PaymentApprovalStatus.PENDING);

            long paymentId = paymentDAO.insert(payment);
            payment.setId(paymentId);
            payment.setGroupName(group.getGroupName());
            payment.setUsername(currentUser.getUsername());

            return payment;
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("uk_payment_user_group_round")) {
                throw new PaymentException("Payment for this round already exists.");
            }
            throw new PaymentException("Failed to submit payment proof. Please try again.");
        }
    }

    public void approvePayment(long paymentId, String reviewMessage) throws PaymentException {
        User currentUser = requireLoggedInUser();

        try {
            Payment payment = paymentDAO.findById(paymentId)
                    .orElseThrow(() -> new PaymentException("Payment not found."));

            if (payment.getApprovalStatus() != PaymentApprovalStatus.PENDING) {
                throw new PaymentException("Only pending payments can be approved.");
            }

            requirePaymentManagePermission(currentUser, payment.getGroupId());

            payment.setStatus(PaymentStatus.COMPLETED);
            payment.setApprovalStatus(PaymentApprovalStatus.APPROVED);
            payment.setAdminReviewMessage(reviewMessage);
            payment.setApprovedBy(currentUser.getId());

            paymentDAO.updateApproval(payment);
        } catch (SQLException e) {
            throw new PaymentException("Failed to approve payment.");
        }
    }

    public void rejectPayment(long paymentId, String reviewMessage) throws PaymentException {
        User currentUser = requireLoggedInUser();

        try {
            Payment payment = paymentDAO.findById(paymentId)
                    .orElseThrow(() -> new PaymentException("Payment not found."));

            if (payment.getApprovalStatus() != PaymentApprovalStatus.PENDING) {
                throw new PaymentException("Only pending payments can be rejected.");
            }

            requirePaymentManagePermission(currentUser, payment.getGroupId());

            payment.setStatus(PaymentStatus.CANCELLED);
            payment.setApprovalStatus(PaymentApprovalStatus.REJECTED);
            payment.setAdminReviewMessage(reviewMessage);
            payment.setApprovedBy(currentUser.getId());

            paymentDAO.updateApproval(payment);
        } catch (SQLException e) {
            throw new PaymentException("Failed to reject payment.");
        }
    }

    public List<Payment> getPendingPaymentsForAdmin() throws PaymentException {
        User user = requireLoggedInUser();
        try {
            if (user.getRole() == Role.ADMIN) {
                return paymentDAO.findPendingForAppAdmin();
            }
            return paymentDAO.findPendingForGroupAdmin(user.getId());
        } catch (SQLException e) {
            throw new PaymentException("Failed to load pending payments.");
        }
    }

    public boolean canManagePaymentApprovals() throws PaymentException {
        User user = requireLoggedInUser();
        try {
            if (user.getRole() == Role.ADMIN) {
                return true;
            }
            for (EqubGroup group : paymentDAO.findGroupsForUser(user.getId())) {
                if (paymentDAO.isGroupAdmin(group.getId(), user.getId())) {
                    return true;
                }
            }
            return false;
        } catch (SQLException e) {
            throw new PaymentException("Failed to check permissions.");
        }
    }

    public List<Payment> getMyPaymentHistory() throws PaymentException {
        User currentUser = requireLoggedInUser();
        try {
            return paymentDAO.findHistoryByUserId(currentUser.getId());
        } catch (SQLException e) {
            throw new PaymentException("Failed to load payment history.");
        }
    }

    public List<Payment> getGroupPaymentHistory(long groupId) throws PaymentException {
        User currentUser = requireLoggedInUser();
        requireGroupAccess(currentUser, groupId);
        try {
            return paymentDAO.findHistoryByGroupId(groupId);
        } catch (SQLException e) {
            throw new PaymentException("Failed to load group payment history.");
        }
    }

    public List<UnpaidMemberView> getUnpaidMembers(long groupId, int roundNumber) throws PaymentException {
        User currentUser = requireLoggedInUser();
        requireGroupAccess(currentUser, groupId);

        if (roundNumber < 1) {
            throw new PaymentException("Round number must be at least 1.");
        }

        try {
            if (groupDAO.findById(groupId).isEmpty()) {
                throw new PaymentException("Group not found.");
            }
            return paymentDAO.findUnpaidMembers(groupId, roundNumber);
        } catch (SQLException e) {
            throw new PaymentException("Failed to load unpaid members.");
        }
    }

    public List<EqubGroup> getMyGroups() throws PaymentException {
        User currentUser = requireLoggedInUser();
        try {
            return paymentDAO.findGroupsForUser(currentUser.getId());
        } catch (SQLException e) {
            throw new PaymentException("Failed to load your groups.");
        }
    }

    private void validatePaymentAmount(BigDecimal amount, BigDecimal expectedAmount) throws PaymentException {
        if (amount == null || expectedAmount == null) {
            throw new PaymentException("Invalid payment amount.");
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new PaymentException("Payment amount must be greater than zero.");
        }
        if (amount.compareTo(expectedAmount) != 0) {
            throw new PaymentException("Payment amount must match group contribution: " + expectedAmount.toPlainString());
        }
    }

    private void requirePaymentManagePermission(User user, long groupId) throws PaymentException, SQLException {
        if (user.getRole() == Role.ADMIN) {
            return;
        }
        if (!paymentDAO.isGroupAdmin(groupId, user.getId())) {
            throw new PaymentException("Only App Admin or Group Admin can approve payments.");
        }
    }

    private void requireGroupAccess(User user, long groupId) throws PaymentException {
        try {
            if (user.getRole() == Role.ADMIN) {
                return;
            }
            if (!paymentDAO.isMember(groupId, user.getId())) {
                throw new PaymentException("You do not have access to this group's payments.");
            }
        } catch (SQLException e) {
            throw new PaymentException("Failed to verify group access.");
        }
    }

    private User requireLoggedInUser() throws PaymentException {
        return SessionManager.getInstance()
                .getCurrentUser()
                .orElseThrow(() -> new PaymentException("You must be logged in."));
    }
}
