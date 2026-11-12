
package za.co.kgosix.learn.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import za.co.kgosix.learn.dto.CurrentUserResponse;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.repository.UserRepository;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository userRepository;

    public AuthController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    // =========================================================
    // GET CURRENT AUTHENTICATED USER
    // =========================================================

    @GetMapping("/me")
    public CurrentUserResponse getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(
                authentication.getPrincipal()
        )) {

            throw new AccessDeniedException(
                    "Authentication required"
            );
        }

        User user = userRepository
                .findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.UNAUTHORIZED,
                                "Authenticated user not found"
                        )
                );

        if (!user.isEnabled()) {
            throw new AccessDeniedException(
                    "User account is disabled"
            );
        }

        return new CurrentUserResponse(
                user.getId(),
                user.getOrganisationId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole()
        );
    }
}
