
package za.co.kgosix.learn.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import za.co.kgosix.learn.dto.CurrentUserResponse;
import za.co.kgosix.learn.dto.LoginRequest;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.repository.UserRepository;
import za.co.kgosix.learn.service.PasswordResetService;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final AuthenticationManager authenticationManager;
    private final PasswordResetService passwordResetService;

    private final HttpSessionSecurityContextRepository
            securityContextRepository =
            new HttpSessionSecurityContextRepository();

    public AuthController(
            UserRepository userRepository,
            AuthenticationManager authenticationManager,
            PasswordResetService passwordResetService
    ) {
        this.userRepository = userRepository;
        this.authenticationManager = authenticationManager;
        this.passwordResetService = passwordResetService;
    }

    // =========================================================
    // LOGIN
    // =========================================================

    @PostMapping("/login")
    public CurrentUserResponse login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {

        Authentication authentication;

        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.email(),
                            request.password()
                    )
            );
        } catch (
                org.springframework.security.core.AuthenticationException ex
        ) {
            throw new BadCredentialsException(
                    "Invalid email or password"
            );
        }

        if (httpRequest.getSession(false) != null) {
            httpRequest.changeSessionId();
        } else {
            httpRequest.getSession(true);
        }

        SecurityContext securityContext =
                SecurityContextHolder.createEmptyContext();

        securityContext.setAuthentication(authentication);

        SecurityContextHolder.setContext(securityContext);

        securityContextRepository.saveContext(
                securityContext,
                httpRequest,
                httpResponse
        );

        return currentUserResponse(authentication);
    }

    // =========================================================
    // CURRENT USER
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

        return currentUserResponse(authentication);
    }

    // =========================================================
    // FORGOT PASSWORD
    // =========================================================

    @PostMapping("/forgot-password")
    public Map<String, String> forgotPassword(
            @RequestBody ForgotPasswordRequest request
    ) {

        if (request == null
                || request.email() == null
                || request.email().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A valid email address is required"
            );
        }

        passwordResetService.requestPasswordReset(
                request.email().trim()
        );

        return Map.of(
                "message",
                "If an account exists for this email, " +
                        "a password reset link will be sent."
        );
    }

    // =========================================================
    // RESET PASSWORD
    // =========================================================

    @PostMapping("/reset-password")
    public Map<String, String> resetPassword(
            @RequestBody ResetPasswordRequest request
    ) {

        if (request == null
                || request.token() == null
                || request.token().isBlank()
                || request.newPassword() == null
                || request.newPassword().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Reset token and new password are required"
            );
        }

        passwordResetService.resetPassword(
                request.token(),
                request.newPassword()
        );

        return Map.of(
                "message",
                "Your password has been reset successfully."
        );
    }

    // =========================================================
    // RESPONSE DTOs
    // =========================================================

    public record ForgotPasswordRequest(
            String email
    ) {
    }

    public record ResetPasswordRequest(
            String token,
            String newPassword
    ) {
    }

    // =========================================================
    // CURRENT USER RESPONSE
    // =========================================================

    private CurrentUserResponse currentUserResponse(
            Authentication authentication
    ) {

        User user = userRepository
                .findByEmailIgnoreCase(
                        authentication.getName()
                )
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
