ALTER TABLE payments ADD COLUMN IF NOT EXISTS failure_reason VARCHAR(2000);

CREATE INDEX IF NOT EXISTS idx_payments_status ON payments(status);
CREATE INDEX IF NOT EXISTS idx_payments_student_course ON payments(student_id, course_id);
CREATE INDEX IF NOT EXISTS idx_payments_invoice_provider_status ON payments(invoice_id, provider, status);
CREATE UNIQUE INDEX IF NOT EXISTS uk_payments_provider_reference
    ON payments(provider, provider_reference)
    WHERE provider_reference IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_invoices_student_course_status ON invoices(student_id, course_id, status);
