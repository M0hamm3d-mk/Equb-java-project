package com.digitalequb.model;

import java.time.LocalDateTime;

public class ChatMessage {

    private long id;
    private long groupId;
    private long senderId;
    private String message;
    private LocalDateTime sentAt;
    private String attachmentFilePath;
    private String attachmentFileName;

    private String senderUsername;
    private String senderFullName;
    private String groupName;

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

    public long getSenderId() {
        return senderId;
    }

    public void setSenderId(long senderId) {
        this.senderId = senderId;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public LocalDateTime getSentAt() {
        return sentAt;
    }

    public void setSentAt(LocalDateTime sentAt) {
        this.sentAt = sentAt;
    }

    public String getSenderUsername() {
        return senderUsername;
    }

    public void setSenderUsername(String senderUsername) {
        this.senderUsername = senderUsername;
    }

    public String getSenderFullName() {
        return senderFullName;
    }

    public void setSenderFullName(String senderFullName) {
        this.senderFullName = senderFullName;
    }

    public String getGroupName() {
        return groupName;
    }

    public void setGroupName(String groupName) {
        this.groupName = groupName;
    }

    public String getSenderDisplayName() {
        if (senderFullName != null && !senderFullName.isBlank()) {
            return senderFullName;
        }
        return senderUsername != null ? senderUsername : "Unknown";
    }

    public String getAttachmentFilePath() {
        return attachmentFilePath;
    }

    public void setAttachmentFilePath(String attachmentFilePath) {
        this.attachmentFilePath = attachmentFilePath;
    }

    public String getAttachmentFileName() {
        return attachmentFileName;
    }

    public void setAttachmentFileName(String attachmentFileName) {
        this.attachmentFileName = attachmentFileName;
    }

    public boolean hasAttachment() {
        return attachmentFilePath != null && !attachmentFilePath.isBlank();
    }

    public String getDisplayBody() {
        if (hasAttachment()) {
            String fileLabel = attachmentFileName != null && !attachmentFileName.isBlank()
                    ? attachmentFileName
                    : "attachment";
            if (message != null && !message.isBlank()) {
                return "[File: " + fileLabel + "] " + message;
            }
            return "[File: " + fileLabel + "]";
        }
        return message != null ? message : "";
    }
}
