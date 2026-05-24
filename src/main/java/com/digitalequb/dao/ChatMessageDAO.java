package com.digitalequb.dao;

import com.digitalequb.model.ChatMessage;
import com.digitalequb.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class ChatMessageDAO {

    private static final String INSERT = """
            INSERT INTO chat_messages (group_id, sender_id, message, attachment_file_path, attachment_file_name)
            VALUES (?, ?, ?, ?, ?)
            """;

    private static final String MESSAGES_BY_GROUP = """
            SELECT cm.id, cm.group_id, cm.sender_id, cm.message, cm.sent_at,
                   cm.attachment_file_path, cm.attachment_file_name,
                   u.username,
                   CONCAT(u.first_name, ' ', u.last_name) AS sender_full_name,
                   g.group_name
            FROM chat_messages cm
            INNER JOIN users u ON u.id = cm.sender_id
            INNER JOIN equb_groups g ON g.id = cm.group_id
            WHERE cm.group_id = ?
            ORDER BY cm.sent_at ASC
            """;

    private static final String IS_MEMBER = """
            SELECT 1 FROM group_members WHERE group_id = ? AND user_id = ? LIMIT 1
            """;

    public long insert(long groupId, long senderId, String message,
                       String attachmentFilePath, String attachmentFileName) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {

            ps.setLong(1, groupId);
            ps.setLong(2, senderId);
            ps.setString(3, message != null ? message : "");

            if (attachmentFilePath == null || attachmentFilePath.isBlank()) {
                ps.setNull(4, Types.VARCHAR);
            } else {
                ps.setString(4, attachmentFilePath);
            }

            if (attachmentFileName == null || attachmentFileName.isBlank()) {
                ps.setNull(5, Types.VARCHAR);
            } else {
                ps.setString(5, attachmentFileName);
            }

            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
                throw new SQLException("Insert chat message failed.");
            }
        }
    }

    public List<ChatMessage> findByGroupId(long groupId) throws SQLException {
        List<ChatMessage> messages = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(MESSAGES_BY_GROUP)) {
            ps.setLong(1, groupId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    messages.add(mapMessage(rs));
                }
            }
        }
        return messages;
    }

    public boolean isMember(long groupId, long userId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(IS_MEMBER)) {
            ps.setLong(1, groupId);
            ps.setLong(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private ChatMessage mapMessage(ResultSet rs) throws SQLException {
        ChatMessage chatMessage = new ChatMessage();
        chatMessage.setId(rs.getLong("id"));
        chatMessage.setGroupId(rs.getLong("group_id"));
        chatMessage.setSenderId(rs.getLong("sender_id"));
        chatMessage.setMessage(rs.getString("message"));
        Timestamp sentAt = rs.getTimestamp("sent_at");
        if (sentAt != null) {
            chatMessage.setSentAt(sentAt.toLocalDateTime());
        }
        chatMessage.setAttachmentFilePath(rs.getString("attachment_file_path"));
        chatMessage.setAttachmentFileName(rs.getString("attachment_file_name"));
        chatMessage.setSenderUsername(rs.getString("username"));
        chatMessage.setSenderFullName(rs.getString("sender_full_name"));
        chatMessage.setGroupName(rs.getString("group_name"));
        return chatMessage;
    }
}
