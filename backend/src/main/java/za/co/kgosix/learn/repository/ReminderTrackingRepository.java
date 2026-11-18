
package za.co.kgosix.learn.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import za.co.kgosix.learn.entity.ReminderTracking;

public interface ReminderTrackingRepository
        extends JpaRepository<ReminderTracking, Long> {

    // =========================================================
    // CHECK WHETHER A REMINDER HAS ALREADY BEEN RECORDED
    // =========================================================

    boolean existsByInternshipIdAndRecipientUserIdAndReminderTypeAndReminderKey(
            Long internshipId,
            Long recipientUserId,
            String reminderType,
            String reminderKey
    );
}
