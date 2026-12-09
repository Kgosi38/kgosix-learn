-- HR rejection returns the entry to the intern for correction and resubmission.
ALTER TABLE logbook_entries DROP CONSTRAINT IF EXISTS chk_logbook_status;
ALTER TABLE logbook_entries
    ADD CONSTRAINT chk_logbook_status
    CHECK (status IN ('DRAFT', 'SUBMITTED', 'APPROVED', 'REJECTED', 'HR_REJECTED'));

ALTER TABLE logbook_audit_events DROP CONSTRAINT IF EXISTS chk_logbook_audit_action;
ALTER TABLE logbook_audit_events
    ADD CONSTRAINT chk_logbook_audit_action
    CHECK (action IN ('CREATED', 'UPDATED', 'SUBMITTED', 'APPROVED', 'REJECTED', 'HR_REJECTED'));

ALTER TABLE logbook_audit_events DROP CONSTRAINT IF EXISTS chk_logbook_audit_previous_status;
ALTER TABLE logbook_audit_events
    ADD CONSTRAINT chk_logbook_audit_previous_status
    CHECK (previous_status IS NULL OR previous_status IN ('DRAFT', 'SUBMITTED', 'APPROVED', 'REJECTED', 'HR_REJECTED'));

ALTER TABLE logbook_audit_events DROP CONSTRAINT IF EXISTS chk_logbook_audit_new_status;
ALTER TABLE logbook_audit_events
    ADD CONSTRAINT chk_logbook_audit_new_status
    CHECK (new_status IN ('DRAFT', 'SUBMITTED', 'APPROVED', 'REJECTED', 'HR_REJECTED'));
