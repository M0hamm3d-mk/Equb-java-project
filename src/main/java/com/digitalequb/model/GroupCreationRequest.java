package com.digitalequb.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class GroupCreationRequest {

    private long id;
    private long requesterUserId;
    private String groupName;
    private String description;
    private BigDecimal contributionAmount;
    private int maxMembers;
    private String applicationLetter;
    private String nationalIdFilePath;
    private GroupCreationRequestStatus status;
    private String adminReviewMessage;
    private LocalDateTime createdAt;
    private LocalDateTime reviewedAt;

    private String requesterUsername;
    private String requesterFullName;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getRequesterUserId() {
        return requesterUserId;
    }

    public void setRequesterUserId(long requesterUserId) {
        this.requesterUserId = requesterUserId;
    }

    public String getGroupName() {
        return groupName;
    }

    public void setGroupName(String groupName) {
        this.groupName = groupName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getContributionAmount() {
        return contributionAmount;
    }

    public void setContributionAmount(BigDecimal contributionAmount) {
        this.contributionAmount = contributionAmount;
    }

    public int getMaxMembers() {
        return maxMembers;
    }

    public void setMaxMembers(int maxMembers) {
        this.maxMembers = maxMembers;
    }

    public String getApplicationLetter() {
        return applicationLetter;
    }

    public void setApplicationLetter(String applicationLetter) {
        this.applicationLetter = applicationLetter;
    }

    public String getNationalIdFilePath() {
        return nationalIdFilePath;
    }

    public void setNationalIdFilePath(String nationalIdFilePath) {
        this.nationalIdFilePath = nationalIdFilePath;
    }

    public GroupCreationRequestStatus getStatus() {
        return status;
    }

    public void setStatus(GroupCreationRequestStatus status) {
        this.status = status;
    }

    public String getAdminReviewMessage() {
        return adminReviewMessage;
    }

    public void setAdminReviewMessage(String adminReviewMessage) {
        this.adminReviewMessage = adminReviewMessage;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(LocalDateTime reviewedAt) {
        this.reviewedAt = reviewedAt;
    }

    public String getRequesterUsername() {
        return requesterUsername;
    }

    public void setRequesterUsername(String requesterUsername) {
        this.requesterUsername = requesterUsername;
    }

    public String getRequesterFullName() {
        return requesterFullName;
    }

    public void setRequesterFullName(String requesterFullName) {
        this.requesterFullName = requesterFullName;
    }
}
