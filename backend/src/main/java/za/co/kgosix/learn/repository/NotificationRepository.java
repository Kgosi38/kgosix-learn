
package za.co.kgosix.learn.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import za.co.kgosix.learn.entity.Notification;

import java.time.OffsetDateTime;
import java.util.Optional;

public interface NotificationRepository
        extends JpaRepository<Notification, Long> {

    // Get notifications belonging to a specific user.
    // Supports pagination and sorting.
    Page<Notification> findByUserId(
            Long userId,
            Pageable pageable
    );

    // Get only unread notifications.
    Page<Notification> findByUserIdAndReadFalse(
            Long userId,
            Pageable pageable
    );

    // Count unread notifications for the dashboard bell.
    long countByUserIdAndReadFalse(Long userId);

    // Find a notification only if it belongs to the user.
    Optional<Notification> findByIdAndUserId(
            Long id,
            Long userId
    );

    // Mark all unread notifications as read.
    @Modifying
    @Query("""
            UPDATE Notification n
            SET n.read = true,
                n.readAt = :readAt
            WHERE n.userId = :userId
              AND n.read = false
            """)
    int markAllAsRead(
            @Param("userId") Long userId,
            @Param("readAt") OffsetDateTime readAt
    );
}
