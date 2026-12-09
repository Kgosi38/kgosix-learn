-- Extend the existing user role constraint without changing existing users.
ALTER TABLE users DROP CONSTRAINT IF EXISTS chk_users_role;
ALTER TABLE users ADD CONSTRAINT chk_users_role
    CHECK (role IN ('PLATFORM_ADMIN', 'ADMIN', 'HR', 'SUPERVISOR', 'INTERN'));

-- HR is an organisation-scoped role. Existing role values remain unchanged.
ALTER TABLE user_invitations DROP CONSTRAINT IF EXISTS chk_invitation_role;
ALTER TABLE user_invitations
    ADD CONSTRAINT chk_invitation_role
    CHECK (role IN ('INTERN', 'SUPERVISOR', 'HR'));

CREATE TABLE logbook_hr_reviews (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    logbook_entry_id BIGINT NOT NULL REFERENCES logbook_entries(id),
    reviewer_user_id BIGINT NOT NULL REFERENCES users(id),
    decision VARCHAR(20) NOT NULL CHECK (decision IN ('VERIFIED', 'REJECTED')),
    feedback TEXT,
    supersedes_review_id BIGINT REFERENCES logbook_hr_reviews(id),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_hr_review_feedback CHECK (decision <> 'REJECTED' OR (feedback IS NOT NULL AND length(btrim(feedback)) > 0))
);
CREATE INDEX idx_logbook_hr_reviews_entry ON logbook_hr_reviews(logbook_entry_id, created_at DESC, id DESC);
CREATE INDEX idx_logbook_hr_reviews_reviewer ON logbook_hr_reviews(reviewer_user_id);

CREATE TABLE logbook_evidence (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    logbook_entry_id BIGINT NOT NULL REFERENCES logbook_entries(id),
    uploaded_by BIGINT NOT NULL REFERENCES users(id),
    object_key VARCHAR(500) NOT NULL UNIQUE,
    original_filename VARCHAR(255) NOT NULL,
    content_type VARCHAR(100) NOT NULL CHECK (content_type IN ('image/jpeg','image/png')),
    size_bytes BIGINT NOT NULL CHECK (size_bytes > 0 AND size_bytes <= 5242880),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_logbook_evidence_entry ON logbook_evidence(logbook_entry_id, created_at);

CREATE TABLE stipend_agreements (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    internship_id BIGINT NOT NULL REFERENCES internships(id),
    organisation_id BIGINT NOT NULL REFERENCES organisations(id),
    intern_id BIGINT NOT NULL REFERENCES users(id),
    monthly_amount NUMERIC(12,2) NOT NULL CHECK (monthly_amount > 0),
    currency VARCHAR(3) NOT NULL DEFAULT 'ZAR' CHECK (currency = 'ZAR'),
    effective_from DATE NOT NULL,
    effective_to DATE,
    expected_payment_day INTEGER NOT NULL DEFAULT 25 CHECK (expected_payment_day BETWEEN 1 AND 28),
    notes TEXT,
    created_by BIGINT NOT NULL REFERENCES users(id),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_stipend_dates CHECK (effective_to IS NULL OR effective_to >= effective_from)
);
CREATE INDEX idx_stipend_agreements_org ON stipend_agreements(organisation_id, internship_id);
CREATE INDEX idx_stipend_agreements_intern ON stipend_agreements(intern_id);

CREATE TABLE stipend_payments (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    stipend_agreement_id BIGINT NOT NULL REFERENCES stipend_agreements(id),
    period_start DATE NOT NULL,
    amount_paid NUMERIC(12,2) NOT NULL CHECK (amount_paid > 0),
    paid_at DATE NOT NULL,
    payment_reference VARCHAR(150),
    notes TEXT,
    recorded_by BIGINT NOT NULL REFERENCES users(id),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_stipend_payment_period UNIQUE (stipend_agreement_id, period_start)
);
CREATE INDEX idx_stipend_payments_agreement ON stipend_payments(stipend_agreement_id, period_start DESC);

-- Preserve HR review decisions as append-only records at the database layer. Payment records have no update/delete API.
CREATE OR REPLACE FUNCTION worktrail_reject_history_mutation() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'This history record is immutable';
    RETURN OLD;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_logbook_hr_reviews_immutable
    BEFORE UPDATE OR DELETE ON logbook_hr_reviews
    FOR EACH ROW EXECUTE FUNCTION worktrail_reject_history_mutation();
