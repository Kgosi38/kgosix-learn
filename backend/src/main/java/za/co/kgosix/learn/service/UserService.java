package za.co.kgosix.learn.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import za.co.kgosix.learn.dto.AssignableUserResponse;
import za.co.kgosix.learn.dto.CreateUserRequest;
import za.co.kgosix.learn.dto.OrganisationUserResponse;
import za.co.kgosix.learn.dto.UpdateOrganisationUserRequest;
import za.co.kgosix.learn.dto.UpdateUserStatusRequest;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.repository.OrganisationRepository;
import za.co.kgosix.learn.repository.UserRepository;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final OrganisationRepository organisationRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository userRepository,
            OrganisationRepository organisationRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.organisationRepository = organisationRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // =========================================================
    // CREATE USER
    // =========================================================

    @Transactional
    public User createUser(CreateUserRequest request) {

        validateOrganisationAndRole(request);

        String email = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An account with this email already exists"
            );
        }

        String fullName = request.fullName().trim();

        String hashedPassword =
                passwordEncoder.encode(request.password());

        User user = new User(
                request.organisationId(),
                fullName,
                email,
                hashedPassword,
                request.role()
        );

        return userRepository.save(user);
    }

    // =========================================================
    // BLOCK DIRECT ORGANISATION USER CREATION
    // =========================================================

    @Transactional
    public User createOrganisationUser(
            CreateUserRequest request
    ) {

        getAuthenticatedOrganisationAdmin();

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Interns, supervisors and HR users must register through a secure invitation"
        );
    }

    // =========================================================
    // GET ASSIGNABLE INTERNS AND SUPERVISORS
    // =========================================================

    @Transactional(readOnly = true)
    public List<AssignableUserResponse> getAssignableUsers() {

        User actor = getAuthenticatedOrganisationAdmin();

        return userRepository
                .findByOrganisationId(actor.getOrganisationId())
                .stream()
                .filter(User::isEnabled)
                .filter(user -> user.getRole() == UserRole.INTERN || user.getRole() == UserRole.SUPERVISOR)
                .sorted(Comparator.comparing(
                        User::getFullName,
                        String.CASE_INSENSITIVE_ORDER
                ))
                .map(AssignableUserResponse::fromUser)
                .toList();
    }

    // =========================================================
    // LIST ALL ORGANISATION INTERNS AND SUPERVISORS
    // =========================================================

    @Transactional(readOnly = true)
    public List<OrganisationUserResponse> getOrganisationUsers() {

        User actor = getAuthenticatedOrganisationAdmin();

        return userRepository
                .findByOrganisationId(actor.getOrganisationId())
                .stream()
                .filter(this::isManageableUser)
                .sorted(Comparator.comparing(
                        User::getFullName,
                        String.CASE_INSENSITIVE_ORDER
                ))
                .map(OrganisationUserResponse::fromUser)
                .toList();
    }

    // =========================================================
    // GET INDIVIDUAL ORGANISATION USER
    // =========================================================

    @Transactional(readOnly = true)
    public OrganisationUserResponse getOrganisationUser(
            Long userId
    ) {

        User user = getManagedUser(userId);

        return OrganisationUserResponse.fromUser(user);
    }

    // =========================================================
    // UPDATE ORGANISATION USER DETAILS
    // =========================================================

    @Transactional
    public OrganisationUserResponse updateOrganisationUser(
            Long userId,
            UpdateOrganisationUserRequest request
    ) {

        User user = getManagedUser(userId);

        if (request.fullName() == null ||
                request.email() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Full name and email are required"
            );
        }

        String fullName = request.fullName().trim();

        String requestedEmail = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        String existingEmail = user.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (fullName.isBlank() ||
                requestedEmail.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Full name and email are required"
            );
        }

        if (fullName.length() > 150) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Full name cannot exceed 150 characters"
            );
        }

        // Administrators cannot change the email address
        // associated with another user's account.

        if (!existingEmail.equals(requestedEmail)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Organisation administrators cannot change registered email addresses"
            );
        }

        // Only the full name can be updated.
        // Email, password, role and organisation are preserved.

        user.setFullName(fullName);

        User updatedUser = userRepository.save(user);

        return OrganisationUserResponse.fromUser(updatedUser);
    }

    // =========================================================
    // ACTIVATE OR DEACTIVATE ORGANISATION USER
    // =========================================================

    @Transactional
    public OrganisationUserResponse updateOrganisationUserStatus(
            Long userId,
            UpdateUserStatusRequest request
    ) {

        User user = getManagedUser(userId);

        if (request.enabled() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Account status is required"
            );
        }

        user.setEnabled(request.enabled());

        User updatedUser = userRepository.save(user);

        return OrganisationUserResponse.fromUser(updatedUser);
    }

    // =========================================================
    // GET USER WITH ORGANISATION OWNERSHIP CHECK
    // =========================================================

    private User getManagedUser(Long userId) {

        User actor = getAuthenticatedOrganisationAdmin();

        User user = userRepository
                .findByIdAndOrganisationId(
                        userId,
                        actor.getOrganisationId()
                )
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Organisation user not found"
                        )
                );

        if (!isManageableUser(user)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Organisation user not found"
            );
        }

        return user;
    }

    // =========================================================
    // ALLOWED MANAGED ACCOUNT ROLES
    // =========================================================

    private boolean isManageableUser(User user) {

        return user.getRole() == UserRole.INTERN ||
                user.getRole() == UserRole.SUPERVISOR ||
                user.getRole() == UserRole.HR;
    }

    // =========================================================
    // GET AUTHENTICATED ORGANISATION ADMIN
    // =========================================================

    private User getAuthenticatedOrganisationAdmin() {

        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        if (authentication == null ||
                !authentication.isAuthenticated()) {

            throw new AccessDeniedException(
                    "Authentication required"
            );
        }

        User actor = userRepository
                .findByEmailIgnoreCase(authentication.getName())
                .filter(User::isEnabled)
                .orElseThrow(() ->
                        new AccessDeniedException(
                                "Active user not found"
                        )
                );

        if (actor.getRole() != UserRole.ADMIN ||
                actor.getOrganisationId() == null) {

            throw new AccessDeniedException(
                    "Organisation administrator access required"
            );
        }

        return actor;
    }

    // =========================================================
    // VALIDATE ORGANISATION AND ROLE
    // =========================================================

    private void validateOrganisationAndRole(
            CreateUserRequest request
    ) {

        if (request.role() == null) {

            throw new IllegalArgumentException(
                    "User role is required"
            );
        }

        if (request.role() == UserRole.PLATFORM_ADMIN) {

            if (request.organisationId() != null) {

                throw new IllegalArgumentException(
                        "Platform administrators cannot belong to an organisation"
                );
            }

        } else {

            if (request.organisationId() == null) {

                throw new IllegalArgumentException(
                        "Organisation is required for this role"
                );
            }

            if (!organisationRepository.existsById(
                    request.organisationId()
            )) {

                throw new IllegalArgumentException(
                        "The selected organisation does not exist"
                );
            }
        }
    }
}