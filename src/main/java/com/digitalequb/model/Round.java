package com.digitalequb.model;

import java.time.LocalDateTime;

public class Round {

    private long id;
    private long groupId;
    private int roundNumber;
    private Long winnerUserId;
    private LocalDateTime roundDate;

    private String groupName;
    private String winnerUsername;
    private String winnerFullName;

    public Round() {
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getGroupId() {
        return groupId;
    }

    public void setGroupId(long groupId) {
        this.groupId = groupId;
    }

    public int getRoundNumber() {
        return roundNumber;
    }

    public void setRoundNumber(int roundNumber) {
        this.roundNumber = roundNumber;
    }

    public Long getWinnerUserId() {
        return winnerUserId;
    }

    public void setWinnerUserId(Long winnerUserId) {
        this.winnerUserId = winnerUserId;
    }

    public LocalDateTime getRoundDate() {
        return roundDate;
    }

    public void setRoundDate(LocalDateTime roundDate) {
        this.roundDate = roundDate;
    }

    public String getGroupName() {
        return groupName;
    }

    public void setGroupName(String groupName) {
        this.groupName = groupName;
    }

    public String getWinnerUsername() {
        return winnerUsername;
    }

    public void setWinnerUsername(String winnerUsername) {
        this.winnerUsername = winnerUsername;
    }

    public String getWinnerFullName() {
        return winnerFullName;
    }

    public void setWinnerFullName(String winnerFullName) {
        this.winnerFullName = winnerFullName;
    }

    public boolean isCompleted() {
        return winnerUserId != null;
    }

    public String getStatusDisplay() {
        return isCompleted() ? "Completed" : "Pending";
    }
}