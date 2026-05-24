-- Digital Equb System — group chat migration
-- Run against database: digital_equb

USE digital_equb;

CREATE TABLE IF NOT EXISTS chat_messages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    group_id BIGINT NOT NULL,
    sender_id BIGINT NOT NULL,
    message TEXT NOT NULL,
    attachment_file_path VARCHAR(500) NULL,
    attachment_file_name VARCHAR(255) NULL,
    sent_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_chat_group FOREIGN KEY (group_id) REFERENCES equb_groups(id) ON DELETE CASCADE,
    CONSTRAINT fk_chat_sender FOREIGN KEY (sender_id) REFERENCES users(id),
    INDEX idx_chat_group_sent (group_id, sent_at)
);
