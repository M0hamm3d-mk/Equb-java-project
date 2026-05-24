package com.digitalequb.service;

import com.digitalequb.dao.ChatMessageDAO;
import com.digitalequb.dao.PaymentDAO;
import com.digitalequb.model.ChatMessage;
import com.digitalequb.model.EqubGroup;
import com.digitalequb.model.User;
import com.digitalequb.util.SessionManager;

import java.sql.SQLException;
import java.util.List;

public class ChatService {

    private static final int MAX_MESSAGE_LENGTH = 2000;

    private final ChatMessageDAO chatDAO = new ChatMessageDAO();
    private final PaymentDAO paymentDAO = new PaymentDAO();

    public List<EqubGroup> getMyChatGroups() throws ChatException {
        User currentUser = requireLoggedInUser();
        try {
            return paymentDAO.findGroupsForUser(currentUser.getId());
        } catch (SQLException e) {
            throw new ChatException("Failed to load your groups.");
        }
    }

    public List<ChatMessage> getGroupMessages(long groupId) throws ChatException {
        User currentUser = requireLoggedInUser();
        requireMembership(currentUser.getId(), groupId);

        try {
            return chatDAO.findByGroupId(groupId);
        } catch (SQLException e) {
            throw new ChatException("Failed to load messages.");
        }
    }

    public ChatMessage sendMessage(long groupId, String messageText) throws ChatException {
        return sendMessage(groupId, messageText, null, null);
    }

    public ChatMessage sendMessage(long groupId, String messageText,
                                 String attachmentFilePath, String attachmentFileName) throws ChatException {
        User currentUser = requireLoggedInUser();
        requireMembership(currentUser.getId(), groupId);

        String trimmed = messageText != null ? messageText.trim() : "";
        boolean hasAttachment = attachmentFilePath != null && !attachmentFilePath.isBlank();

        if (trimmed.isEmpty() && !hasAttachment) {
            throw new ChatException("Type a message or attach a file.");
        }
        if (trimmed.length() > MAX_MESSAGE_LENGTH) {
            throw new ChatException("Message is too long (max " + MAX_MESSAGE_LENGTH + " characters).");
        }
        if (hasAttachment && (attachmentFileName == null || attachmentFileName.isBlank())) {
            throw new ChatException("Attachment file name is required.");
        }

        try {
            long messageId = chatDAO.insert(
                    groupId,
                    currentUser.getId(),
                    trimmed,
                    attachmentFilePath,
                    attachmentFileName
            );
            return findMessageById(groupId, messageId, currentUser, trimmed, attachmentFilePath, attachmentFileName);
        } catch (SQLException e) {
            throw new ChatException("Failed to send message.");
        }
    }

    private ChatMessage findMessageById(long groupId, long messageId, User currentUser,
                                        String trimmed, String attachmentFilePath, String attachmentFileName)
            throws SQLException, ChatException {
        return chatDAO.findByGroupId(groupId).stream()
                .filter(m -> m.getId() == messageId)
                .findFirst()
                .orElseGet(() -> buildFallbackMessage(messageId, groupId, currentUser, trimmed,
                        attachmentFilePath, attachmentFileName));
    }

    private ChatMessage buildFallbackMessage(long messageId, long groupId, User currentUser,
                                             String trimmed, String attachmentFilePath, String attachmentFileName) {
        ChatMessage fallback = new ChatMessage();
        fallback.setId(messageId);
        fallback.setGroupId(groupId);
        fallback.setSenderId(currentUser.getId());
        fallback.setMessage(trimmed);
        fallback.setAttachmentFilePath(attachmentFilePath);
        fallback.setAttachmentFileName(attachmentFileName);
        fallback.setSenderUsername(currentUser.getUsername());
        fallback.setSenderFullName(currentUser.getFirstName() + " " + currentUser.getLastName());
        return fallback;
    }

    private void requireMembership(long userId, long groupId) throws ChatException {
        try {
            if (!chatDAO.isMember(groupId, userId)) {
                throw new ChatException("Only group members can access this chat.");
            }
        } catch (SQLException e) {
            throw new ChatException("Failed to verify group membership.");
        }
    }

    private User requireLoggedInUser() throws ChatException {
        return SessionManager.getInstance().getCurrentUser()
                .orElseThrow(() -> new ChatException("You must be logged in."));
    }
}
