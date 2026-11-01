-- Phase 7 reporting indexes. Reports remain read-only and derive from source-of-truth tables.
CREATE INDEX IF NOT EXISTS idx_invoice_reporting_period_status ON invoices (billing_period, status);
CREATE INDEX IF NOT EXISTS idx_payment_reporting_paid_status ON payments (paid_at, status);
CREATE INDEX IF NOT EXISTS idx_contract_reporting_end_status ON contracts (end_date, status);
CREATE INDEX IF NOT EXISTS idx_request_reporting_created_status ON requests (created_at, status);
CREATE INDEX IF NOT EXISTS idx_violation_reporting_occurred_type ON violations (occurred_at, violation_type);
CREATE INDEX IF NOT EXISTS idx_audit_reporting_created_action ON audit_logs (created_at, action);
