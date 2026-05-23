package com.digitalequb.service;

import com.digitalequb.dao.RoundDAO;
import com.digitalequb.model.EqubGroup;
import com.digitalequb.model.Role;
import com.digitalequb.model.Round;
import com.digitalequb.model.UnpaidMemberView;
import com.digitalequb.model.User;
import com.digitalequb.util.SessionManager;

import java.sql.SQLException;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public class RoundService {

    private final RoundDAO roundDAO = new RoundDAO();

    public Round generateNextRound(long groupId) throws RoundException {
        User currentUser = requireLoggedInUser();
        requireManagePermission(currentUser, groupId);

        try {
            EqubGroup group = roundDAO.findGroupById(groupId)
                    .orElseThrow(() -> new RoundException("Group not found."));

            int nextRoundNumber = roundDAO.getMaxRoundNumber(groupId) + 1;

            if (nextRoundNumber > group.getMaxMembers()) {
                throw new RoundException("Maximum rounds for this group reached (" + group.getMaxMembers() + ").");
            }

            if (roundDAO.roundExists(groupId, nextRoundNumber)) {
                throw new RoundException("Round " + nextRoundNumber + " already exists.");
            }

            long roundId = roundDAO.insertRound(groupId, nextRoundNumber);

            Round round = new Round();
            round.setId(roundId);
            round.setGroupId(groupId);
            round.setRoundNumber(nextRoundNumber);
            round.setGroupName(group.getGroupName());
            return round;
        } catch (SQLException e) {
            throw new RoundException("Failed to generate round.");
        }
    }

    public Round selectWinnerRandomly(long groupId, int roundNumber) throws RoundException {
        User currentUser = requireLoggedInUser();
        requireManagePermission(currentUser, groupId);

        if (roundNumber < 1) {
            throw new RoundException("Round number must be at least 1.");
        }

        try {
            Round round = roundDAO.findRound(groupId, roundNumber)
                    .orElseThrow(() -> new RoundException("Round not found. Generate the round first."));

            if (round.isCompleted()) {
                throw new RoundException("Winner already selected for round " + roundNumber + ".");
            }

            List<UnpaidMemberView> eligible = roundDAO.findEligibleWinners(groupId, roundNumber);
            if (eligible.isEmpty()) {
                throw new RoundException("No eligible members. Everyone must pay for this round, and previous winners are excluded.");
            }

            Collections.shuffle(eligible);
            UnpaidMemberView winner = eligible.get(0);

            roundDAO.setWinner(groupId, roundNumber, winner.getUserId());

            round.setWinnerUserId(winner.getUserId());
            round.setWinnerUsername(winner.getUsername());
            round.setWinnerFullName(winner.getFullName());
            return round;
        } catch (SQLException e) {
            throw new RoundException("Failed to select winner.");
        }
    }

    public List<Round> getRoundsByGroup(long groupId) throws RoundException {
        User currentUser = requireLoggedInUser();
        requireGroupAccess(currentUser, groupId);

        try {
            return roundDAO.findRoundsByGroupId(groupId);
        } catch (SQLException e) {
            throw new RoundException("Failed to load rounds.");
        }
    }

    public List<Round> getCompletedRounds(long groupId) throws RoundException {
        return getRoundsByGroup(groupId).stream()
                .filter(Round::isCompleted)
                .toList();
    }

    public int getCompletedRoundCount(long groupId) throws RoundException {
        User currentUser = requireLoggedInUser();
        requireGroupAccess(currentUser, groupId);

        try {
            return roundDAO.countCompletedRounds(groupId);
        } catch (SQLException e) {
            throw new RoundException("Failed to count completed rounds.");
        }
    }

    public List<UnpaidMemberView> getEligibleMembers(long groupId, int roundNumber) throws RoundException {
        User currentUser = requireLoggedInUser();
        requireGroupAccess(currentUser, groupId);

        if (roundNumber < 1) {
            throw new RoundException("Round number must be at least 1.");
        }

        try {
            if (!roundDAO.roundExists(groupId, roundNumber)) {
                throw new RoundException("Round not found. Generate the round first.");
            }
            return roundDAO.findEligibleWinners(groupId, roundNumber);
        } catch (SQLException e) {
            throw new RoundException("Failed to load eligible members.");
        }
    }

    public List<EqubGroup> getMyGroups() throws RoundException {
        User currentUser = requireLoggedInUser();
        try {
            return roundDAO.findGroupsForUser(currentUser.getId());
        } catch (SQLException e) {
            throw new RoundException("Failed to load groups.");
        }
    }

    public boolean canManageRounds(long groupId) throws RoundException {
        User user = requireLoggedInUser();
        try {
            return canManage(user, groupId);
        } catch (SQLException e) {
            throw new RoundException("Failed to check permissions.");
        }
    }

    private void requireManagePermission(User user, long groupId) throws RoundException {
        try {
            if (!canManage(user, groupId)) {
                throw new RoundException("Only App Admin or Group Admin can manage rounds.");
            }
        } catch (SQLException e) {
            throw new RoundException("Failed to verify permissions.");
        }
    }

    private void requireGroupAccess(User user, long groupId) throws RoundException {
        try {
            if (user.getRole() == Role.ADMIN) {
                return;
            }
            if (!roundDAO.isMember(groupId, user.getId())) {
                throw new RoundException("You do not have access to this group's rounds.");
            }
        } catch (SQLException e) {
            throw new RoundException("Failed to verify group access.");
        }
    }

    private boolean canManage(User user, long groupId) throws SQLException {
        if (user.getRole() == Role.ADMIN) {
            return true;
        }
        Optional<String> role = roundDAO.getMemberRole(groupId, user.getId());
        return role.isPresent() && "GROUP_ADMIN".equals(role.get());
    }

    private User requireLoggedInUser() throws RoundException {
        return SessionManager.getInstance()
                .getCurrentUser()
                .orElseThrow(() -> new RoundException("You must be logged in."));
    }
}