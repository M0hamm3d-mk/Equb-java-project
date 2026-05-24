-- Digital Equb System — chat file sharing
-- Run against database: digital_equb (after migration_v3_group_chat.sql)

USE digital_equb;

ALTER TABLE chat_messages
    ADD COLUMN attachment_file_path VARCHAR(500) NULL,
    ADD COLUMN attachment_file_name VARCHAR(255) NULL;
