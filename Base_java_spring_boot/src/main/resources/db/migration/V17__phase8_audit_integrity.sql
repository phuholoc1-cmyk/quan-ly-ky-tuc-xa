-- Phase 8: bảo vệ quan hệ người thực hiện và tối ưu trang tra cứu Audit Log.
-- Dữ liệu lịch sử có thể còn tham chiếu tài khoản đã bị xóa vật lý ở bản cũ.
-- Chuẩn hóa về NULL trước khi tạo khóa ngoại để migration có thể chạy an toàn.
UPDATE audit_logs audit
SET user_id = NULL
WHERE user_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM users app_user WHERE app_user.id = audit.user_id);

ALTER TABLE audit_logs
    ADD CONSTRAINT fk_audit_logs_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL;

CREATE INDEX IF NOT EXISTS idx_audit_logs_action_created_at
    ON audit_logs (action, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_audit_logs_ip_created_at
    ON audit_logs (ip_address, created_at DESC);
