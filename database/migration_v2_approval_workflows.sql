-- Digital Equb System — approval workflows migration
-- Run against database: digital_equb

USE digital_equb;

-- Feature 1: Group creation requests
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

-- Feature 2: Join request file upload & review (run once; skip if columns already exist)
ALTER TABLE join_requests
    ADD COLUMN national_id_file_path VARCHAR(500) NULL,
    ADD COLUMN admin_review_message TEXT NULL,
    ADD COLUMN reviewed_at DATETIME NULL;

-- Feature 3: Payment screenshot approval (run once; skip if columns already exist)
ALTER TABLE payments
    ADD COLUMN screenshot_file_path VARCHAR(500) NULL,
    ADD COLUMN approval_status VARCHAR(20) NOT NULL DEFAULT 'APPROVED',
    ADD COLUMN admin_review_message TEXT NULL,
    ADD COLUMN approved_by BIGINT NULL,
    ADD COLUMN approved_at DATETIME NULL;

-- Backfill existing completed payments as approved
UPDATE payments
SET approval_status = 'APPROVED'
WHERE approval_status IS NULL OR approval_status = '';

UPDATE payments
SET approval_status = 'APPROVED', status = 'COMPLETED'
WHERE status = 'COMPLETED' AND (approval_status IS NULL OR approval_status = '');
