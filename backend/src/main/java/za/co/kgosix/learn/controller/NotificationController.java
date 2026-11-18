
package za.co.kgosix.learn.controller;

import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import za.co.kgosix.learn.entity.Notification;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.repository.UserRepository;
import za.co.kgosix.learn.service.NotificationService;

import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final UserRepository userRepository;

    public NotificationController(
            NotificationService notificationService,
            UserRepository userRepository
    ) {
        this.notificationService = notificationService;
        this.userRepository = userRepository;
    }

    // =========================================================
    // GET ALL NOTIFICATIONS
    // =========================================================

    @GetMapping
    public Page<Notification> getNotifications(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return notificationService.getNotifications(
                currentUser().getId(),
                page,
                size
        );
    }

    // =========================================================
    // GET UNREAD NOTIFICATIONS
    // =========================================================

    @GetMapping("/unread")
    public Page<Notification> getUnreadNotifications(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return notificationService.getUnreadNotifications(
                currentUser().getId(),
                page,
                size
        );
    }

    // =========================================================
    // GET UNREAD COUNT
    // =========================================================

    @GetMapping("/unread-count")
    public Map<String, Long> getUnreadCount() {
        long count = notificationService.getUnreadCount(
                currentUser().getId()
        );

        return Map.of("unreadCount", count);
    }

    // =========================================================
    // MARK ONE NOTIFICATION AS READ
    // =========================================================

    @PatchMapping("/{id}/read")
    public Notification markAsRead(
            @PathVariable Long id
    ) {
        return notificationService.markAsRead(
                id,
                currentUser().getId()
        );
    }

    // =========================================================
    // MARK ALL NOTIFICATIONS AS READ
    // =========================================================

    @PatchMapping("/read-all")
    public ResponseEntity<Map<String, Integer>> markAllAsRead() {

        int updated = notificationService.markAllAsRead(
                currentUser().getId()
        );

        return ResponseEntity.ok(
                Map.of("updated", updated)
        );
    }

    // =========================================================
    // GET CURRENT AUTHENTICATED USER
    // =========================================================

    private User currentUser() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getPrincipal() instanceof String
                && "anonymousUser".equals(
                authentication.getPrincipal()
        )) {

            throw new AccessDeniedException(
                    "Authentication required"
            );
        }

        return userRepository
                .findByEmailIgnoreCase(authentication.getName())
                .filter(User::isEnabled)
                .orElseThrow(() -> new AccessDeniedException(
                        "Active user not found"
                ));
    }
}
