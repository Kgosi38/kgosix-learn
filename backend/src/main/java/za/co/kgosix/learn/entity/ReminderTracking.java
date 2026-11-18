
package za.co.kgosix.learn.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import org.hibernate.annotations.Generated;

import java.time.OffsetDateTime;

@Entity
@Table(
        name = "reminder_tracking",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uq_reminder_tracking",
                        columnNames = {
                                "internship_id",
                                "recipient_user_id",
                                "reminder_type",
                                "reminder_key"
                        }
                )
        }
)
public class ReminderTracking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "internship_id", nullable = false)
    private Long internshipId;

    @Column(name = "recipient_user_id", nullable = false)
    private Long recipientUserId;

    @Column(
            name = "reminder_type",
            nullable = false,
            length = 50
    )
    private String reminderType;

    @Column(
            name = "reminder_key",
            nullable = false,
            length = 150
    )
    private String reminderKey;

    @Generated
    @Column(
            name = "last_sent_at",
            nullable = false,
            insertable = false,
            updatable = false
    )
    private OffsetDateTime lastSentAt;

    protected ReminderTracking() {
    }

    public ReminderTracking(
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

        if (reminderType == null || reminderType.isBlank()
                || reminderType.length() > 50) {
            throw new IllegalArgumentException(
                    "Invalid reminder type"
            );
        }

        if (reminderKey == null || reminderKey.isBlank()
                || reminderKey.length() > 150) {
            throw new IllegalArgumentException(
                    "Invalid reminder key"
            );
        }

        this.internshipId = internshipId;
        this.recipientUserId = recipientUserId;
        this.reminderType = reminderType;
        this.reminderKey = reminderKey;
    }

    public Long getId() {
        return id;
    }

    public Long getInternshipId() {
        return internshipId;
    }

    public Long getRecipientUserId() {
        return recipientUserId;
    }

    public String getReminderType() {
        return reminderType;
    }

    public String getReminderKey() {
        return reminderKey;
    }

    public OffsetDateTime getLastSentAt() {
        return lastSentAt;
    }
}
