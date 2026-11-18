
package za.co.kgosix.learn.service;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import za.co.kgosix.learn.entity.Notification;
import za.co.kgosix.learn.event.NotificationCreatedEvent;
import za.co.kgosix.learn.repository.NotificationRepository;

import java.time.OffsetDateTime;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final ApplicationEventPublisher eventPublisher;

    public NotificationService(
            NotificationRepository notificationRepository,
            ApplicationEventPublisher eventPublisher
    ) {
        this.notificationRepository = notificationRepository;
        this.eventPublisher = eventPublisher;
    }

    // =========================================================
    // CREATE NOTIFICATION
    // =========================================================

    @Transactional
    public Notification createNotification(
            Long userId,
            String notificationType,
            String title,
            String message,
            Long relatedLogbookEntryId
    ) {

        if (userId == null
                || notificationType == null
                || notificationType.isBlank()
                || title == null
                || title.isBlank()
                || message == null
                || message.isBlank()) {

            throw new IllegalArgumentException(
                    "Notification details are required"
            );
        }

        Notification notification = new Notification(
                userId,
                notificationType,
                title,
                message,
                relatedLogbookEntryId
        );

        Notification savedNotification =
                notificationRepository.save(notification);

        eventPublisher.publishEvent(
                new NotificationCreatedEvent(
                        savedNotification.getId(),
                        userId,
                        notificationType,
                        title,
                        message
                )
        );

        return savedNotification;
    }

    // =========================================================
    // GET USER NOTIFICATIONS
    // =========================================================

    @Transactional(readOnly = true)
    public Page<Notification> getNotifications(
            Long userId,
            int page,
            int size
    ) {

        validateUserId(userId);
        validatePagination(page, size);

        PageRequest pageable = createPageRequest(page, size);

        return notificationRepository.findByUserId(
                userId,
                pageable
        );
    }

    // =========================================================
    // GET UNREAD NOTIFICATIONS
    // =========================================================

    @Transactional(readOnly = true)
    public Page<Notification> getUnreadNotifications(
            Long userId,
            int page,
            int size
    ) {

        validateUserId(userId);
        validatePagination(page, size);

        PageRequest pageable = createPageRequest(page, size);

        return notificationRepository.findByUserIdAndReadFalse(
                userId,
                pageable
        );
    }

    // =========================================================
    // COUNT UNREAD NOTIFICATIONS
    // =========================================================

    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId) {

        validateUserId(userId);

        return notificationRepository.countByUserIdAndReadFalse(
                userId
        );
    }

    // =========================================================
    // MARK ONE NOTIFICATION AS READ
    // =========================================================

    @Transactional
    public Notification markAsRead(
            Long notificationId,
            Long userId
    ) {

        if (notificationId == null || userId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Notification ID and user ID are required"
            );
        }

        Notification notification = notificationRepository
                .findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Notification not found"
                ));

        notification.markAsRead();

        return notificationRepository.save(notification);
    }

    // =========================================================
    // MARK ALL NOTIFICATIONS AS READ
    // =========================================================

    @Transactional
    public int markAllAsRead(Long userId) {

        validateUserId(userId);

        return notificationRepository.markAllAsRead(
                userId,
                OffsetDateTime.now()
        );
    }

    // =========================================================
    // VALIDATION HELPERS
    // =========================================================

    private void validateUserId(Long userId) {

        if (userId == null) {
            throw new IllegalArgumentException(
                    "User ID is required"
            );
        }
    }

    private void validatePagination(int page, int size) {

        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid pagination parameters"
            );
        }
    }

    private PageRequest createPageRequest(int page, int size) {

        return PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Direction.DESC,
                        "createdAt",
                        "id"
                )
        );
    }
}
