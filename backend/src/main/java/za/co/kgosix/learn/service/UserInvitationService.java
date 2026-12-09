package za.co.kgosix.learn.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import za.co.kgosix.learn.dto.AcceptInvitationRequest;
import za.co.kgosix.learn.dto.CreateInvitationRequest;
import za.co.kgosix.learn.dto.CreateUserRequest;
import za.co.kgosix.learn.dto.UserInvitationResponse;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.entity.UserInvitation;
import za.co.kgosix.learn.enums.InvitationStatus;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.repository.UserInvitationRepository;
import za.co.kgosix.learn.repository.UserRepository;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class UserInvitationService {

    private static final long INVITATION_EXPIRY_HOURS = 48;

    private static final long RESEND_COOLDOWN_MINUTES = 5;

    private final UserInvitationRepository invitationRepository;
    private final UserRepository userRepository;
    private final UserService userService;
    private final RegistrationTokenService tokenService;
    private final UserInvitationEmailService emailService;

    public UserInvitationService(
            UserInvitationRepository invitationRepository,
            UserRepository userRepository,
            UserService userService,
            RegistrationTokenService tokenService,
            UserInvitationEmailService emailService
    ) {
        this.invitationRepository = invitationRepository;
        this.userRepository = userRepository;
        this.userService = userService;
        this.tokenService = tokenService;
        this.emailService = emailService;
    }

    // =========================================================
    // CREATE INVITATION
    // =========================================================

    @Transactional
    public UserInvitationResponse createInvitation(
            CreateInvitationRequest request
    ) {

        User administrator = getAuthenticatedAdministrator();

        validateInvitationRole(request.role());

        String fullName = request.fullName().trim();

        String email = normalizeEmail(request.email());

        validateAccountAvailability(email);

        if (invitationRepository
                .existsByOrganisationIdAndEmailIgnoreCaseAndStatus(
                        administrator.getOrganisationId(),
                        email,
                        InvitationStatus.PENDING
                )) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An invitation already exists for this email. " +
                            "Resend or cancel the existing invitation."
            );
        }

        OffsetDateTime now = OffsetDateTime.now();

        String token = tokenService.generateToken();

        String tokenHash = tokenService.hashToken(token);

        UserInvitation invitation = new UserInvitation(
                administrator.getOrganisationId(),
                administrator.getId(),
                fullName,
                email,
                request.role(),
                tokenHash,
                now.plusHours(INVITATION_EXPIRY_HOURS),
                now
        );

        UserInvitation savedInvitation;

        try {

            savedInvitation =
                    invitationRepository.saveAndFlush(invitation);

        } catch (DataIntegrityViolationException exception) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Unable to create invitation. " +
                            "Refresh and check existing invitations."
            );
        }

        sendInvitationAfterCommit(
                email,
                fullName,
                request.role(),
                token
        );

        return UserInvitationResponse.fromEntity(savedInvitation);
    }

    // =========================================================
    // LIST ORGANISATION INVITATIONS
    // =========================================================

    @Transactional(readOnly = true)
    public List<UserInvitationResponse> getInvitations() {

        User administrator = getAuthenticatedAdministrator();

        return invitationRepository
                .findByOrganisationIdOrderByCreatedAtDesc(
                        administrator.getOrganisationId()
                )
                .stream()
                .map(UserInvitationResponse::fromEntity)
                .toList();
    }

    // =========================================================
    // GET INDIVIDUAL INVITATION
    // =========================================================

    @Transactional(readOnly = true)
    public UserInvitationResponse getInvitation(
            Long invitationId
    ) {

        User administrator = getAuthenticatedAdministrator();

        UserInvitation invitation = invitationRepository
                .findByIdAndOrganisationId(
                        invitationId,
                        administrator.getOrganisationId()
                )
                .orElseThrow(this::invitationNotFound);

        return UserInvitationResponse.fromEntity(invitation);
    }

    // =========================================================
    // RESEND INVITATION
    // =========================================================

    @Transactional
    public UserInvitationResponse resendInvitation(
            Long invitationId
    ) {

        User administrator = getAuthenticatedAdministrator();

        UserInvitation invitation = getLockedInvitation(
                invitationId,
                administrator.getOrganisationId()
        );

        if (invitation.getStatus() != InvitationStatus.PENDING) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only pending or expired invitations can be resent."
            );
        }

        validateAccountAvailability(invitation.getEmail());

        OffsetDateTime now = OffsetDateTime.now();

        OffsetDateTime nextAllowedResend =
                invitation.getLastSentAt()
                        .plusMinutes(RESEND_COOLDOWN_MINUTES);

        if (now.isBefore(nextAllowedResend)) {

            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Please wait five minutes before resending."
            );
        }

        String token = tokenService.generateToken();

        String tokenHash = tokenService.hashToken(token);

        invitation.renew(
                tokenHash,
                now.plusHours(INVITATION_EXPIRY_HOURS),
                now
        );

        UserInvitation updatedInvitation =
                invitationRepository.saveAndFlush(invitation);

        sendInvitationAfterCommit(
                invitation.getEmail(),
                invitation.getFullName(),
                invitation.getRole(),
                token
        );

        return UserInvitationResponse.fromEntity(updatedInvitation);
    }

    // =========================================================
    // CANCEL INVITATION
    // =========================================================

    @Transactional
    public UserInvitationResponse cancelInvitation(
            Long invitationId
    ) {

        User administrator = getAuthenticatedAdministrator();

        UserInvitation invitation = getLockedInvitation(
                invitationId,
                administrator.getOrganisationId()
        );

        if (invitation.getStatus() != InvitationStatus.PENDING) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This invitation cannot be cancelled."
            );
        }

        invitation.revoke(
                administrator.getId(),
                OffsetDateTime.now()
        );

        UserInvitation updatedInvitation =
                invitationRepository.saveAndFlush(invitation);

        return UserInvitationResponse.fromEntity(updatedInvitation);
    }

    // =========================================================
    // ACCEPT INVITATION
    // =========================================================

    @Transactional
    public void acceptInvitation(
            AcceptInvitationRequest request
    ) {

        if (!tokenService.isValidTokenFormat(request.token())) {
            throw invalidInvitation();
        }

        validatePassword(
                request.password(),
                request.confirmPassword()
        );

        String tokenHash =
                tokenService.hashToken(request.token());

        UserInvitation invitation = invitationRepository
                .findByTokenHashForUpdate(tokenHash)
                .orElseThrow(this::invalidInvitation);

        OffsetDateTime now = OffsetDateTime.now();

        if (!invitation.canBeAccepted(now)) {
            throw invalidInvitation();
        }

        validateInvitationRole(invitation.getRole());

        if (userRepository.existsByEmailIgnoreCase(
                invitation.getEmail()
        )) {
            throw invalidInvitation();
        }

        CreateUserRequest createUserRequest =
                new CreateUserRequest(
                        invitation.getOrganisationId(),
                        invitation.getFullName(),
                        invitation.getEmail(),
                        request.password(),
                        invitation.getRole()
                );

        try {

            User createdUser =
                    userService.createUser(createUserRequest);

            invitation.markAccepted(
                    createdUser.getId(),
                    now
            );

            invitationRepository.saveAndFlush(invitation);

        } catch (DataIntegrityViolationException exception) {

            throw invalidInvitation();

        } catch (ResponseStatusException exception) {

            if (exception.getStatusCode()
                    .equals(HttpStatus.CONFLICT)) {
                throw invalidInvitation();
            }

            throw exception;
        }
    }

    // =========================================================
    // SECURE ORGANISATION OWNERSHIP
    // =========================================================

    private UserInvitation getLockedInvitation(
            Long invitationId,
            Long organisationId
    ) {

        return invitationRepository
                .findByIdAndOrganisationIdForUpdate(
                        invitationId,
                        organisationId
                )
                .orElseThrow(this::invitationNotFound);
    }

    // =========================================================
    // AUTHENTICATED ORGANISATION ADMINISTRATOR
    // =========================================================

    private User getAuthenticatedAdministrator() {

        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        if (authentication == null ||
                !authentication.isAuthenticated()) {

            throw new AccessDeniedException(
                    "Authentication required."
            );
        }

        User administrator = userRepository
                .findByEmailIgnoreCase(authentication.getName())
                .filter(User::isEnabled)
                .orElseThrow(() ->
                        new AccessDeniedException(
                                "Active administrator not found."
                        )
                );

        if (administrator.getRole() != UserRole.ADMIN ||
                administrator.getOrganisationId() == null) {

            throw new AccessDeniedException(
                    "Organisation administrator access required."
            );
        }

        return administrator;
    }

    // =========================================================
    // ROLE VALIDATION
    // =========================================================

    private void validateInvitationRole(UserRole role) {

        if (role != UserRole.INTERN &&
                role != UserRole.SUPERVISOR &&
                role != UserRole.HR) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only interns, supervisors and HR users can be invited."
            );
        }
    }

    // =========================================================
    // EMAIL VALIDATION
    // =========================================================

    private String normalizeEmail(String email) {

        if (email == null || email.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Email address is required."
            );
        }

        return email.trim()
                .toLowerCase(Locale.ROOT);
    }

    private void validateAccountAvailability(String email) {

        if (userRepository.existsByEmailIgnoreCase(email)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This email address is unavailable for registration."
            );
        }
    }

    // =========================================================
    // PASSWORD VALIDATION
    // =========================================================

    private void validatePassword(
            String password,
            String confirmPassword
    ) {

        if (password == null ||
                password.isBlank() ||
                password.length() < 12 ||
                password.getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password must contain at least 12 characters " +
                            "and must not exceed 72 UTF-8 bytes."
            );
        }

        if (!password.equals(confirmPassword)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Passwords do not match."
            );
        }
    }

    // =========================================================
    // EMAIL DELIVERY AFTER DATABASE COMMIT
    // =========================================================

    private void sendInvitationAfterCommit(
            String email,
            String fullName,
            UserRole role,
            String token
    ) {

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCommit() {

                        emailService.sendInvitationEmail(
                                email,
                                fullName,
                                role,
                                token
                        );
                    }
                }
        );
    }

    // =========================================================
    // ERROR RESPONSES
    // =========================================================

    private ResponseStatusException invitationNotFound() {

        return new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Invitation not found."
        );
    }

    private ResponseStatusException invalidInvitation() {

        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "This invitation is invalid, expired, " +
                        "cancelled or has already been used."
        );
    }
}