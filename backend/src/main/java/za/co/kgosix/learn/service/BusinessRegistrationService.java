package za.co.kgosix.learn.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import za.co.kgosix.learn.config.LegalVersions;
import za.co.kgosix.learn.dto.*;
import za.co.kgosix.learn.entity.BusinessRegistration;
import za.co.kgosix.learn.entity.Organisation;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.BusinessRegistrationStatus;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.repository.BusinessRegistrationRepository;
import za.co.kgosix.learn.repository.UserRepository;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;

@Service
public class BusinessRegistrationService {

    private static final int VERIFICATION_HOURS = 24;
    private static final int ACTIVATION_HOURS = 48;
    private static final int RESEND_COOLDOWN_MINUTES = 5;

    private final BusinessRegistrationRepository registrationRepository;
    private final UserRepository userRepository;
    private final OrganisationService organisationService;
    private final UserService userService;
    private final RegistrationTokenService tokenService;
    private final BusinessRegistrationEmailService emailService;

    public BusinessRegistrationService(
            BusinessRegistrationRepository registrationRepository,
            UserRepository userRepository,
            OrganisationService organisationService,
            UserService userService,
            RegistrationTokenService tokenService,
            BusinessRegistrationEmailService emailService
    ) {
        this.registrationRepository = registrationRepository;
        this.userRepository = userRepository;
        this.organisationService = organisationService;
        this.userService = userService;
        this.tokenService = tokenService;
        this.emailService = emailService;
    }

    // =========================================================
    // PUBLIC BUSINESS REGISTRATION
    // =========================================================

    @Transactional
    public void registerBusiness(
            BusinessRegistrationRequest request
    ) {

        validateLegalAcceptance(request);

        String email = normaliseEmail(request.email());

        String registrationNumber = request.registrationNumber()
                .trim()
                .toUpperCase(Locale.ROOT)
                .replaceAll("\\s+", "");

        if (registrationNumber.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Registration number is required"
            );
        }

        // Generic response prevents account enumeration.

        if (userRepository.existsByEmailIgnoreCase(email)
                || registrationRepository.existsByEmailIgnoreCase(email)
                || registrationRepository.existsByRegistrationNumber(
                registrationNumber
        )) {
            return;
        }

        OffsetDateTime now = now();

        BusinessRegistration registration =
                new BusinessRegistration();

        registration.setOrganisationName(
                request.organisationName().trim()
        );

        registration.setRegistrationNumber(
                registrationNumber
        );

        registration.setIndustry(
                request.industry().trim()
        );

        registration.setContactNumber(
                request.contactNumber().trim()
        );

        registration.setEstimatedInterns(
                request.estimatedInterns()
        );

        registration.setRepresentativeName(
                request.representativeName().trim()
        );

        registration.setEmail(email);

        registration.setStatus(
                BusinessRegistrationStatus.PENDING_VERIFICATION
        );

        registration.setTermsVersion(
                LegalVersions.TERMS_VERSION
        );

        registration.setTermsAcceptedAt(now);

        registration.setPrivacyPolicyVersion(
                LegalVersions.PRIVACY_POLICY_VERSION
        );

        registration.setPrivacyAcknowledgedAt(now);

        registration.setRepresentativeAuthorised(true);

        String token = tokenService.generateToken();

        registration.setVerificationTokenHash(
                tokenService.hashToken(token)
        );

        registration.setVerificationExpiresAt(
                now.plusHours(VERIFICATION_HOURS)
        );

        registrationRepository.saveAndFlush(registration);

        afterCommit(() ->
                emailService.sendVerificationEmail(email, token)
        );
    }

    // =========================================================
    // VERIFY EMAIL AND AUTOMATICALLY ALLOW ACTIVATION
    // =========================================================

    @Transactional
    public void verifyEmail(String token) {

        validateTokenFormat(token);

        BusinessRegistration registration =
                registrationRepository
                        .findByVerificationTokenHashForUpdate(
                                tokenService.hashToken(token)
                        )
                        .orElseThrow(this::invalidToken);

        OffsetDateTime currentTime = now();

        if (registration.getStatus()
                != BusinessRegistrationStatus.PENDING_VERIFICATION
                || registration.getVerificationExpiresAt() == null
                || !registration.getVerificationExpiresAt()
                .isAfter(currentTime)) {

            throw invalidToken();
        }

        if (userRepository.existsByEmailIgnoreCase(
                registration.getEmail()
        )) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Registration is unavailable. Contact support"
            );
        }

        // Record successful email verification.

        registration.setEmailVerifiedAt(currentTime);

        // Consume the verification token.

        registration.setVerificationTokenHash(null);

        registration.setVerificationExpiresAt(null);

        // Automatically permit account activation.
        // APPROVED does not mean independent business verification.

        registration.setStatus(
                BusinessRegistrationStatus.APPROVED
        );

        // No manual reviewer was involved.

        registration.setReviewedBy(null);

        registration.setReviewedAt(null);

        // Generate a separate, single-use activation token.

        String activationToken =
                tokenService.generateToken();

        registration.setActivationTokenHash(
                tokenService.hashToken(activationToken)
        );

        registration.setActivationExpiresAt(
                currentTime.plusHours(ACTIVATION_HOURS)
        );

        registrationRepository.saveAndFlush(registration);

        String email = registration.getEmail();

        afterCommit(() ->
                emailService.sendActivationEmail(
                        email,
                        activationToken
                )
        );
    }

    // =========================================================
    // PLATFORM ADMIN: LIST REGISTRATIONS
    // =========================================================

    @Transactional(readOnly = true)
    public List<BusinessRegistrationResponse>
    getAllRegistrations() {

        requirePlatformAdmin();

        return registrationRepository
                .findAllByOrderByCreatedAtDesc()
                .stream()
                .map(BusinessRegistrationResponse::fromEntity)
                .toList();
    }

    // =========================================================
    // PLATFORM ADMIN: FILTER REGISTRATIONS
    // =========================================================

    @Transactional(readOnly = true)
    public List<BusinessRegistrationResponse>
    getRegistrationsByStatus(
            BusinessRegistrationStatus status
    ) {

        requirePlatformAdmin();

        return registrationRepository
                .findByStatusOrderByCreatedAtDesc(status)
                .stream()
                .map(BusinessRegistrationResponse::fromEntity)
                .toList();
    }

    // =========================================================
    // PLATFORM ADMIN: VIEW REGISTRATION
    // =========================================================

    @Transactional(readOnly = true)
    public BusinessRegistrationResponse getRegistration(Long id) {

        requirePlatformAdmin();

        BusinessRegistration registration =
                registrationRepository.findById(id)
                        .orElseThrow(this::registrationNotFound);

        return BusinessRegistrationResponse.fromEntity(
                registration
        );
    }

    // =========================================================
    // PLATFORM ADMIN: APPROVE LEGACY REGISTRATIONS
    // =========================================================

    @Transactional
    public BusinessRegistrationResponse approveRegistration(
            Long id
    ) {

        User reviewer = requirePlatformAdmin();

        BusinessRegistration registration =
                registrationRepository.findByIdForUpdate(id)
                        .orElseThrow(this::registrationNotFound);

        if (registration.getStatus()
                != BusinessRegistrationStatus.PENDING_APPROVAL) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only legacy applications awaiting approval "
                            + "can be manually approved"
            );
        }

        if (registration.getEmailVerifiedAt() == null) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Business email must be verified first"
            );
        }

        if (userRepository.existsByEmailIgnoreCase(
                registration.getEmail()
        )) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The representative email is already in use"
            );
        }

        String token = tokenService.generateToken();

        registration.setStatus(
                BusinessRegistrationStatus.APPROVED
        );

        registration.setReviewedBy(reviewer.getId());

        registration.setReviewedAt(now());

        registration.setActivationTokenHash(
                tokenService.hashToken(token)
        );

        registration.setActivationExpiresAt(
                now().plusHours(ACTIVATION_HOURS)
        );

        registrationRepository.saveAndFlush(registration);

        String email = registration.getEmail();

        afterCommit(() ->
                emailService.sendActivationEmail(email, token)
        );

        return BusinessRegistrationResponse.fromEntity(
                registration
        );
    }

    // =========================================================
    // PLATFORM ADMIN: REJECT UNACTIVATED REGISTRATION
    // =========================================================

    @Transactional
    public BusinessRegistrationResponse rejectRegistration(
            Long id,
            BusinessRegistrationRejectionRequest request
    ) {

        User reviewer = requirePlatformAdmin();

        BusinessRegistration registration =
                registrationRepository.findByIdForUpdate(id)
                        .orElseThrow(this::registrationNotFound);

        BusinessRegistrationStatus status =
                registration.getStatus();

        if (status != BusinessRegistrationStatus.PENDING_VERIFICATION
                && status != BusinessRegistrationStatus.PENDING_APPROVAL
                && status != BusinessRegistrationStatus.APPROVED) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only unactivated registrations can be rejected"
            );
        }

        if (registration.getOrganisationId() != null) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An activated organisation cannot be rejected"
            );
        }

        String reason = request.reason().trim();

        if (reason.length() < 5 || reason.length() > 500) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid rejection reason"
            );
        }

        registration.setStatus(
                BusinessRegistrationStatus.REJECTED
        );

        registration.setReviewedBy(reviewer.getId());

        registration.setReviewedAt(now());

        registration.setRejectionReason(reason);

        registration.setVerificationTokenHash(null);

        registration.setVerificationExpiresAt(null);

        registration.setActivationTokenHash(null);

        registration.setActivationExpiresAt(null);

        registrationRepository.saveAndFlush(registration);

        String email = registration.getEmail();

        afterCommit(() ->
                emailService.sendRejectionEmail(email)
        );

        return BusinessRegistrationResponse.fromEntity(
                registration
        );
    }

    // =========================================================
    // SELF-SERVICE BUSINESS ACCOUNT ACTIVATION
    // =========================================================

    @Transactional
    public void activateAccount(
            BusinessAccountActivationRequest request
    ) {

        validateTokenFormat(request.token());

        validatePasswords(
                request.password(),
                request.confirmPassword()
        );

        BusinessRegistration registration =
                registrationRepository
                        .findByActivationTokenHashForUpdate(
                                tokenService.hashToken(
                                        request.token()
                                )
                        )
                        .orElseThrow(this::invalidToken);

        if (registration.getStatus()
                != BusinessRegistrationStatus.APPROVED
                || registration.getActivationExpiresAt() == null
                || !registration.getActivationExpiresAt()
                .isAfter(now())
                || registration.getEmailVerifiedAt() == null
                || !registration.isRepresentativeAuthorised()
                || registration.getOrganisationId() != null) {

            throw invalidToken();
        }

        if (userRepository.existsByEmailIgnoreCase(
                registration.getEmail()
        )) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Account activation is unavailable. Contact support"
            );
        }

        // Organisation and administrator are created atomically.

        Organisation organisation =
                organisationService.createOrganisation(
                        new CreateOrganisationRequest(
                                registration.getOrganisationName(),
                                registration.getEmail()
                        )
                );

        // Always create an organisation administrator.
        // The public registration process cannot assign PLATFORM_ADMIN.

        userService.createUser(
                new CreateUserRequest(
                        organisation.getId(),
                        registration.getRepresentativeName(),
                        registration.getEmail(),
                        request.password(),
                        UserRole.ADMIN
                )
        );

        registration.setOrganisationId(
                organisation.getId()
        );

        registration.setStatus(
                BusinessRegistrationStatus.ACTIVATED
        );

        registration.setActivatedAt(now());

        // Consume the activation token.

        registration.setActivationTokenHash(null);

        registration.setActivationExpiresAt(null);

        registrationRepository.saveAndFlush(registration);
    }

    // =========================================================
    // RESEND VERIFICATION OR ACTIVATION EMAIL
    // =========================================================

    @Transactional
    public void resendEmail(
            BusinessRegistrationResendRequest request
    ) {

        String email = normaliseEmail(request.email());

        BusinessRegistration registration =
                registrationRepository
                        .findByEmailForUpdate(email)
                        .orElse(null);

        if (registration == null) {
            return;
        }

        if (userRepository.existsByEmailIgnoreCase(email)) {
            return;
        }

        OffsetDateTime currentTime = now();

        if (registration.getStatus()
                == BusinessRegistrationStatus.PENDING_VERIFICATION) {

            OffsetDateTime expiresAt =
                    registration.getVerificationExpiresAt();

            if (expiresAt != null
                    && expiresAt.minusHours(VERIFICATION_HOURS)
                    .plusMinutes(RESEND_COOLDOWN_MINUTES)
                    .isAfter(currentTime)) {

                return;
            }

            String token = tokenService.generateToken();

            registration.setVerificationTokenHash(
                    tokenService.hashToken(token)
            );

            registration.setVerificationExpiresAt(
                    currentTime.plusHours(VERIFICATION_HOURS)
            );

            registrationRepository.saveAndFlush(registration);

            afterCommit(() ->
                    emailService.sendVerificationEmail(email, token)
            );

        } else if (registration.getStatus()
                == BusinessRegistrationStatus.APPROVED
                && registration.getEmailVerifiedAt() != null
                && registration.getOrganisationId() == null) {

            OffsetDateTime expiresAt =
                    registration.getActivationExpiresAt();

            if (expiresAt != null
                    && expiresAt.minusHours(ACTIVATION_HOURS)
                    .plusMinutes(RESEND_COOLDOWN_MINUTES)
                    .isAfter(currentTime)) {

                return;
            }

            String token = tokenService.generateToken();

            registration.setActivationTokenHash(
                    tokenService.hashToken(token)
            );

            registration.setActivationExpiresAt(
                    currentTime.plusHours(ACTIVATION_HOURS)
            );

            registrationRepository.saveAndFlush(registration);

            afterCommit(() ->
                    emailService.sendActivationEmail(email, token)
            );
        }
    }

    // =========================================================
    // LEGAL ACCEPTANCE VALIDATION
    // =========================================================

    private void validateLegalAcceptance(
            BusinessRegistrationRequest request
    ) {

        if (!Boolean.TRUE.equals(request.termsAccepted())
                || !Boolean.TRUE.equals(request.privacyAcknowledged())
                || !Boolean.TRUE.equals(
                request.representativeAuthorised()
        )) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "All required legal confirmations must be completed"
            );
        }

        if (!LegalVersions.TERMS_VERSION.equals(
                request.termsVersion()
        ) || !LegalVersions.PRIVACY_POLICY_VERSION.equals(
                request.privacyPolicyVersion()
        )) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please review the latest legal documents"
            );
        }
    }

    // =========================================================
    // PASSWORD VALIDATION
    // =========================================================

    private void validatePasswords(
            String password,
            String confirmPassword
    ) {

        if (password == null
                || password.isBlank()
                || password.length() < 12
                || password.getBytes(StandardCharsets.UTF_8)
                .length > 72) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password must contain at least 12 characters"
                            + " and no more than 72 UTF-8 bytes"
            );
        }

        if (!password.equals(confirmPassword)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Passwords do not match"
            );
        }
    }

    // =========================================================
    // PLATFORM ADMIN AUTHORISATION
    // =========================================================

    private User requirePlatformAdmin() {

        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new AccessDeniedException(
                    "Authentication required"
            );
        }

        User actor = userRepository
                .findByEmailIgnoreCase(authentication.getName())
                .filter(User::isEnabled)
                .orElseThrow(() ->
                        new AccessDeniedException(
                                "Active user required"
                        )
                );

        if (actor.getRole() != UserRole.PLATFORM_ADMIN) {

            throw new AccessDeniedException(
                    "Platform administrator access required"
            );
        }

        return actor;
    }

    // =========================================================
    // TOKEN VALIDATION
    // =========================================================

    private void validateTokenFormat(String token) {

        if (!tokenService.isValidTokenFormat(token)) {

            throw invalidToken();
        }
    }

    private ResponseStatusException invalidToken() {

        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid or expired registration link"
        );
    }

    private ResponseStatusException registrationNotFound() {

        return new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Business registration not found"
        );
    }

    // =========================================================
    // EMAIL NORMALISATION
    // =========================================================

    private String normaliseEmail(String email) {

        return email.trim().toLowerCase(Locale.ROOT);
    }

    private OffsetDateTime now() {

        return OffsetDateTime.now(ZoneOffset.UTC);
    }

    // =========================================================
    // SEND EMAIL ONLY AFTER DATABASE COMMIT
    // =========================================================

    private void afterCommit(Runnable action) {

        TransactionSynchronizationManager
                .registerSynchronization(
                        new TransactionSynchronization() {

                            @Override
                            public void afterCommit() {
                                action.run();
                            }
                        }
                );
    }
}