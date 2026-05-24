-- Apply missing tables/columns for Digital Equb System
-- Safe to run more than once (skips existing objects where noted)

USE digital_equb;

-- Group creation requests (Feature 1)
CREATE TABLE IF NOT EXISTS group_creation_requests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    requester_user_id BIGINT NOT NULL,
    group_name VARCHAR(255) NOT NULL,
    description TEXT,
    contribution_amount DECIMAL(12, 2) NOT NULL,
    max_members INT NOT NULL,
    application_letter TEXT NOT NULL,
    national_id_file_path VARCHAR(500) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    admin_review_message TEXT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    reviewed_at DATETIME NULL,
    CONSTRAINT fk_gcr_requester FOREIGN KEY (requester_user_id) REFERENCES users(id),
    INDEX idx_gcr_status (status),
    INDEX idx_gcr_requester (requester_user_id)
);

-- Join request file columns (Feature 2) — ignore error if columns already exist
SET @db = DATABASE();

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'join_requests' AND COLUMN_NAME = 'national_id_file_path') = 0,
    'ALTER TABLE join_requests ADD COLUMN national_id_file_path VARCHAR(500) NULL',
    'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'join_requests' AND COLUMN_NAME = 'admin_review_message') = 0,
    'ALTER TABLE join_requests ADD COLUMN admin_review_message TEXT NULL',
    'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'join_requests' AND COLUMN_NAME = 'reviewed_at') = 0,
    'ALTER TABLE join_requests ADD COLUMN reviewed_at DATETIME NULL',
    'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- Payment approval columns (Feature 3)
SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'payments' AND COLUMN_NAME = 'screenshot_file_path') = 0,
    'ALTER TABLE payments ADD COLUMN screenshot_file_path VARCHAR(500) NULL',
    'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'payments' AND COLUMN_NAME = 'approval_status') = 0,
    'ALTER TABLE payments ADD COLUMN approval_status VARCHAR(20) NOT NULL DEFAULT ''APPROVED''',
    'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'payments' AND COLUMN_NAME = 'admin_review_message') = 0,
    'ALTER TABLE payments ADD COLUMN admin_review_message TEXT NULL',
    'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'payments' AND COLUMN_NAME = 'approved_by') = 0,
    'ALTER TABLE payments ADD COLUMN approved_by BIGINT NULL',
    'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'payments' AND COLUMN_NAME = 'approved_at') = 0,
    'ALTER TABLE payments ADD COLUMN approved_at DATETIME NULL',
    'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

UPDATE payments SET approval_status = 'APPROVED' WHERE approval_status IS NULL OR approval_status = '';
UPDATE payments SET approval_status = 'APPROVED', status = 'COMPLETED'
WHERE status = 'COMPLETED' AND approval_status = 'APPROVED';

-- Group chat (Feature chat)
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

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'chat_messages' AND COLUMN_NAME = 'attachment_file_path') = 0,
    'ALTER TABLE chat_messages ADD COLUMN attachment_file_path VARCHAR(500) NULL',
    'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'chat_messages' AND COLUMN_NAME = 'attachment_file_name') = 0,
    'ALTER TABLE chat_messages ADD COLUMN attachment_file_name VARCHAR(255) NULL',
    'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
