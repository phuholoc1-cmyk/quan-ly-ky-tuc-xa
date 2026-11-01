-- Persistent email delivery state for important Phase 6 notifications.
ALTER TABLE notifications ADD COLUMN email_delivery_status VARCHAR(20) NOT NULL DEFAULT 'PENDING';
ALTER TABLE notifications ADD COLUMN email_attempt_count INTEGER NOT NULL DEFAULT 0;
ALTER TABLE notifications ADD COLUMN email_last_error VARCHAR(1000);
ALTER TABLE notifications ADD COLUMN email_sent_at TIMESTAMP;
ALTER TABLE notifications ADD CONSTRAINT chk_notification_email_status
    CHECK (email_delivery_status IN ('PENDING', 'SENT', 'FAILED', 'NOT_REQUESTED'));
ALTER TABLE notifications ADD CONSTRAINT chk_notification_email_attempts CHECK (email_attempt_count >= 0);
CREATE INDEX idx_notification_email_retry ON notifications(email_delivery_status, email_attempt_count, created_at);
