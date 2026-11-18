
-- WorkTrail V13
-- Record when logbook entries are submitted for approval.

ALTER TABLE logbook_entries
    ADD COLUMN submitted_at TIMESTAMP WITH TIME ZONE;

-- Existing submitted entries do not have a reliable
-- historical submission timestamp.
-- Leave submitted_at NULL rather than inventing a date.

-- Improve queries for pending supervisor approvals.
CREATE INDEX idx_logbook_entries_status_submitted_at
    ON logbook_entries (status, submitted_at)
    WHERE status = 'SUBMITTED';
