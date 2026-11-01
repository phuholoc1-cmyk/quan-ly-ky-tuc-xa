-- Phase 6.1: student requests and incidents
CREATE TABLE request_types (
    id UUID PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    description TEXT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    deleted_at TIMESTAMP,
    deleted_by VARCHAR(100)
);

CREATE TABLE requests (
    id UUID PRIMARY KEY,
    request_code VARCHAR(40) NOT NULL UNIQUE,
    user_id UUID NOT NULL REFERENCES users(id),
    request_type_id UUID NOT NULL REFERENCES request_types(id),
    title VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,
    priority VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    assigned_to UUID REFERENCES users(id),
    resolved_by UUID REFERENCES users(id),
    resolution_note TEXT,
    assigned_at TIMESTAMP,
    resolved_at TIMESTAMP,
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    deleted_at TIMESTAMP,
    deleted_by VARCHAR(100),
    CONSTRAINT chk_request_priority CHECK (priority IN ('LOW', 'NORMAL', 'HIGH', 'URGENT')),
    CONSTRAINT chk_request_status CHECK (status IN ('PENDING', 'PROCESSING', 'RESOLVED', 'REJECTED'))
);

CREATE TABLE request_attachments (
    id UUID PRIMARY KEY,
    request_id UUID NOT NULL REFERENCES requests(id),
    uploaded_by UUID NOT NULL REFERENCES users(id),
    original_name VARCHAR(255) NOT NULL,
    stored_name VARCHAR(255) NOT NULL UNIQUE,
    content_type VARCHAR(100) NOT NULL,
    file_size BIGINT NOT NULL,
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    deleted_at TIMESTAMP,
    deleted_by VARCHAR(100),
    CONSTRAINT chk_request_attachment_size CHECK (file_size > 0 AND file_size <= 5242880)
);

CREATE INDEX idx_request_user_created ON requests(user_id, created_at DESC);
CREATE INDEX idx_request_status_priority ON requests(status, priority, created_at);
CREATE INDEX idx_request_attachment_request ON request_attachments(request_id, created_at);

INSERT INTO request_types(id, code, name, description, active)
VALUES
    ('61000000-0000-0000-0000-000000000001', 'INCIDENT', 'Báo sự cố', 'Hư hỏng hoặc sự cố tại khu nội trú', TRUE),
    ('61000000-0000-0000-0000-000000000002', 'MAINTENANCE', 'Yêu cầu sửa chữa', 'Yêu cầu kiểm tra và sửa chữa cơ sở vật chất', TRUE),
    ('61000000-0000-0000-0000-000000000003', 'SERVICE', 'Yêu cầu dịch vụ', 'Yêu cầu hỗ trợ dịch vụ nội trú', TRUE),
    ('61000000-0000-0000-0000-000000000004', 'OTHER', 'Yêu cầu khác', 'Các yêu cầu vận hành khác', TRUE);
