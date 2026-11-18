
CREATE TABLE notifications (
                               id BIGSERIAL PRIMARY KEY,

                               user_id BIGINT NOT NULL
                                   REFERENCES users(id) ON DELETE CASCADE,

                               notification_type VARCHAR(50) NOT NULL,

                               title VARCHAR(200) NOT NULL,

                               message TEXT NOT NULL,

                               related_logbook_entry_id BIGINT
                                   REFERENCES logbook_entries(id) ON DELETE SET NULL,

                               is_read BOOLEAN NOT NULL DEFAULT FALSE,

                               created_at TIMESTAMP WITH TIME ZONE
                                   NOT NULL DEFAULT CURRENT_TIMESTAMP,

                               read_at TIMESTAMP WITH TIME ZONE
);

CREATE INDEX idx_notifications_user_created
    ON notifications (user_id, created_at DESC);

CREATE INDEX idx_notifications_user_unread
    ON notifications (user_id, is_read);
