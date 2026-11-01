-- Phase 6.2-6.5: room transfer, room return, violations and notifications

CREATE TABLE transfer_requests (
    id UUID PRIMARY KEY,
    request_code VARCHAR(40) NOT NULL UNIQUE,
    user_id UUID NOT NULL REFERENCES users(id),
    from_assignment_id UUID NOT NULL REFERENCES room_assignments(id),
    requested_room_id UUID REFERENCES rooms(id),
    target_bed_id UUID REFERENCES beds(id),
    new_assignment_id UUID REFERENCES room_assignments(id),
    reason TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    review_note TEXT,
    reviewed_by UUID REFERENCES users(id),
    reviewed_at TIMESTAMP,
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    deleted_at TIMESTAMP,
    deleted_by VARCHAR(100),
    CONSTRAINT chk_transfer_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED'))
);
CREATE UNIQUE INDEX uq_transfer_user_pending ON transfer_requests(user_id)
    WHERE status = 'PENDING' AND deleted_at IS NULL;
CREATE INDEX idx_transfer_status_created ON transfer_requests(status, created_at DESC);

CREATE TABLE return_requests (
    id UUID PRIMARY KEY,
    request_code VARCHAR(40) NOT NULL UNIQUE,
    user_id UUID NOT NULL REFERENCES users(id),
    assignment_id UUID NOT NULL REFERENCES room_assignments(id),
    contract_id UUID NOT NULL REFERENCES contracts(id),
    requested_return_date DATE NOT NULL,
    reason TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    inspection_note TEXT,
    additional_charge NUMERIC(15,2) NOT NULL DEFAULT 0,
    charge_invoice_id UUID REFERENCES invoices(id),
    review_note TEXT,
    reviewed_by UUID REFERENCES users(id),
    reviewed_at TIMESTAMP,
    completed_at TIMESTAMP,
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    deleted_at TIMESTAMP,
    deleted_by VARCHAR(100),
    CONSTRAINT chk_return_status CHECK (status IN ('PENDING', 'DEBT_PENDING', 'COMPLETED', 'REJECTED')),
    CONSTRAINT chk_return_charge CHECK (additional_charge >= 0)
);
CREATE UNIQUE INDEX uq_return_user_open ON return_requests(user_id)
    WHERE status IN ('PENDING', 'DEBT_PENDING') AND deleted_at IS NULL;
CREATE INDEX idx_return_status_created ON return_requests(status, created_at DESC);

CREATE TABLE violations (
    id UUID PRIMARY KEY,
    violation_code VARCHAR(40) NOT NULL UNIQUE,
    user_id UUID NOT NULL REFERENCES users(id),
    violation_type VARCHAR(30) NOT NULL,
    description TEXT NOT NULL,
    evidence_url VARCHAR(1000),
    fine_amount NUMERIC(15,2) NOT NULL DEFAULT 0,
    invoice_id UUID REFERENCES invoices(id),
    occurred_at TIMESTAMP NOT NULL,
    recorded_by UUID NOT NULL REFERENCES users(id),
    status VARCHAR(20) NOT NULL DEFAULT 'RECORDED',
    appeal_reason TEXT,
    resolution_note TEXT,
    resolved_by UUID REFERENCES users(id),
    resolved_at TIMESTAMP,
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    deleted_at TIMESTAMP,
    deleted_by VARCHAR(100),
    CONSTRAINT chk_violation_type CHECK (violation_type IN ('DISCIPLINE', 'PROPERTY_DAMAGE', 'SAFETY', 'NOISE', 'OTHER')),
    CONSTRAINT chk_violation_status CHECK (status IN ('RECORDED', 'APPEALED', 'RESOLVED')),
    CONSTRAINT chk_violation_fine CHECK (fine_amount >= 0)
);
CREATE INDEX idx_violation_user_created ON violations(user_id, created_at DESC);
CREATE INDEX idx_violation_status_created ON violations(status, created_at DESC);

CREATE TABLE notifications (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id),
    title VARCHAR(200) NOT NULL,
    content TEXT NOT NULL,
    notification_type VARCHAR(40) NOT NULL,
    reference_id UUID,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    read_at TIMESTAMP,
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    deleted_at TIMESTAMP,
    deleted_by VARCHAR(100)
);
CREATE INDEX idx_notification_user_read_created ON notifications(user_id, is_read, created_at DESC);
