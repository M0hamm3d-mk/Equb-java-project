package com.digitalequb.model;

import java.time.LocalDateTime;

public class GroupMemberView {

    private long userId;
    private String username;
    private String firstName;
    private String lastName;
    private String email;
    private LocalDateTime joinedAt;
    private GroupMemberRole memberRole;

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public LocalDateTime getJoinedAt() {
        return joinedAt;
    }

    public void setJoinedAt(LocalDateTime joinedAt) {
        this.joinedAt = joinedAt;
    }

    public GroupMemberRole getMemberRole() {
        return memberRole;
    }

    public void setMemberRole(GroupMemberRole memberRole) {
        this.memberRole = memberRole;
    }

    public String getFullName() {
        return firstName + " " + lastName;
    }

    public String getRoleDisplayName() {
        if (memberRole == GroupMemberRole.GROUP_ADMIN) {
            return "Group Admin";
        }
        return "Member";
    }
}