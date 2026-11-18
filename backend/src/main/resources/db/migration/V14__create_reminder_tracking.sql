
-- WorkTrail V14
-- Track automatic reminders to prevent duplicate notifications.

CREATE TABLE reminder_tracking (
                                   id BIGSERIAL PRIMARY KEY,

                                   internship_id BIGINT NOT NULL
                                       REFERENCES internships(id) ON DELETE CASCADE,

                                   recipient_user_id BIGINT NOT NULL
                                       REFERENCES users(id) ON DELETE CASCADE,

                                   reminder_type VARCHAR(50) NOT NULL,

                                   reminder_key VARCHAR(150) NOT NULL,

                                   last_sent_at TIMESTAMP WITH TIME ZONE
                                       NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                   CONSTRAINT uq_reminder_tracking
                                       UNIQUE (
                                               internship_id,
                                               recipient_user_id,
                                               reminder_type,
                                               reminder_key
                                           )
);

CREATE INDEX idx_reminder_tracking_internship
    ON reminder_tracking (internship_id);

CREATE INDEX idx_reminder_tracking_recipient
    ON reminder_tracking (recipient_user_id);
