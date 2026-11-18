package za.co.kgosix.learn.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReminderTrackingService {

    private final JdbcTemplate jdbcTemplate;

    public ReminderTrackingService(
            JdbcTemplate jdbcTemplate
    ) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // =========================================================
    // REGISTER REMINDER WITHOUT CREATING DUPLICATES
    // =========================================================

    @Transactional
    public boolean registerReminder(
            Long internshipId,
            Long recipientUserId,
            String reminderType,
            String reminderKey
    ) {

        if (internshipId == null || recipientUserId == null) {
            throw new IllegalArgumentException(
                    "Internship and recipient IDs are required"
            );
        }

        if (reminderType == null
                || reminderType.isBlank()
                || reminderType.length() > 50) {
            throw new IllegalArgumentException(
                    "Invalid reminder type"
            );
        }

        if (reminderKey == null
                || reminderKey.isBlank()
                || reminderKey.length() > 150) {
            throw new IllegalArgumentException(
                    "Invalid reminder key"
            );
        }

        String sql = """
                INSERT INTO reminder_tracking (
                    internship_id,
                    recipient_user_id,
                    reminder_type,
                    reminder_key
                )
                VALUES (?, ?, ?, ?)
                ON CONFLICT ON CONSTRAINT uq_reminder_tracking
                DO NOTHING
                """;

        int insertedRows = jdbcTemplate.update(
                sql,
                internshipId,
                recipientUserId,
                reminderType,
                reminderKey
        );

        return insertedRows == 1;
    }
}