package com.digitalequb.model;

import java.time.LocalDateTime;

public class JoinRequest {

    private long id;
    private long userId;
    private long groupId;
    private JoinRequestStatus status;
    private LocalDateTime requestDate;
    private String nationalIdFilePath;
    private String adminReviewMessage;
    private LocalDateTime reviewedAt;

    private String username;
    private String userFullName;
    private String groupName;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public long getGroupId() {
        return groupId;
    }

    public void setGroupId(long groupId) {
        this.groupId = groupId;
    }

    public JoinRequestStatus getStatus() {
        return status;
    }

    public void setStatus(JoinRequestStatus status) {
        this.status = status;
    }

    public LocalDateTime getRequestDate() {
        return requestDate;
    }

    public void setRequestDate(LocalDateTime requestDate) {
        this.requestDate = requestDate;
    }

    public String getNationalIdFilePath() {
        return nationalIdFilePath;
    }

    public void setNationalIdFilePath(String nationalIdFilePath) {
        this.nationalIdFilePath = nationalIdFilePath;
    }

    public String getAdminReviewMessage() {
        return adminReviewMessage;
    }

    public void setAdminReviewMessage(String adminReviewMessage) {
        this.adminReviewMessage = adminReviewMessage;
    }

    public LocalDateTime getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(LocalDateTime reviewedAt) {
        this.reviewedAt = reviewedAt;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getUserFullName() {
        return userFullName;
    }

    public void setUserFullName(String userFullName) {
        this.userFullName = userFullName;
    }

    public String getGroupName() {
        return groupName;
    }

    public void setGroupName(String groupName) {
        this.groupName = groupName;
    }
}