
package za.co.kgosix.learn.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import za.co.kgosix.learn.dto.CreateInternshipRequest;
import za.co.kgosix.learn.dto.SupervisorInternshipResponse;
import za.co.kgosix.learn.entity.Internship;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.InternshipStatus;
import za.co.kgosix.learn.enums.LogbookStatus;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.repository.InternshipRepository;
import za.co.kgosix.learn.repository.LogbookEntryRepository;
import za.co.kgosix.learn.repository.OrganisationRepository;
import za.co.kgosix.learn.repository.UserRepository;

import java.util.List;

@Service
public class InternshipService {

    private final InternshipRepository internshipRepository;
    private final OrganisationRepository organisationRepository;
    private final UserRepository userRepository;
    private final LogbookEntryRepository logbookEntryRepository;

    public InternshipService(
            InternshipRepository internshipRepository,
            OrganisationRepository organisationRepository,
            UserRepository userRepository,
            LogbookEntryRepository logbookEntryRepository
    ) {
        this.internshipRepository = internshipRepository;
        this.organisationRepository = organisationRepository;
        this.userRepository = userRepository;
        this.logbookEntryRepository = logbookEntryRepository;
    }

    // =========================================================
    // CREATE INTERNSHIP
    // =========================================================

    @Transactional
    public Internship createInternship(
            CreateInternshipRequest request
    ) {

        User actor = currentUser();

        if (actor.getRole() != UserRole.PLATFORM_ADMIN) {

            if (actor.getRole() != UserRole.ADMIN ||
                    !request.organisationId().equals(
                            actor.getOrganisationId())) {

                throw new AccessDeniedException(
                        "Not authorised for this organisation"
                );
            }
        }

        if (!organisationRepository.existsById(
                request.organisationId())) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Organisation not found"
            );
        }

        User intern = userRepository
                .findById(request.internId())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Intern not found"
                        )
                );

        User supervisor = userRepository
                .findById(request.supervisorId())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Supervisor not found"
                        )
                );

        if (!intern.isEnabled() ||
                !supervisor.isEnabled()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Assigned users must be enabled"
            );
        }

        if (intern.getRole() != UserRole.INTERN ||
                supervisor.getRole() != UserRole.SUPERVISOR) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid intern or supervisor role"
            );
        }

        if (!request.organisationId().equals(
                intern.getOrganisationId()) ||
                !request.organisationId().equals(
                        supervisor.getOrganisationId())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Intern and supervisor must belong "
                            + "to the same organisation"
            );
        }

        if (request.endDate() != null &&
                request.endDate().isBefore(
                        request.startDate())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "End date cannot be before start date"
            );
        }

        Internship internship = new Internship(
                request.organisationId(),
                intern.getId(),
                supervisor.getId(),
                request.title().trim(),
                request.startDate(),
                request.endDate(),
                request.requiredHours()
        );

        return internshipRepository.save(internship);
    }

    // =========================================================
    // GET MY INTERNSHIPS
    // =========================================================

    @Transactional(readOnly = true)
    public List<Internship> getMyInternships() {

        User actor = currentUser();

        return switch (actor.getRole()) {

            case PLATFORM_ADMIN ->
                    internshipRepository.findAll();

            case ADMIN, HR ->
                    internshipRepository.findByOrganisationId(
                            actor.getOrganisationId()
                    );

            case SUPERVISOR ->
                    internshipRepository.findBySupervisorId(
                            actor.getId()
                    );

            case INTERN ->
                    internshipRepository.findByInternId(
                            actor.getId()
                    );
        };
    }

    // =========================================================
    // GET SUPERVISOR INTERNSHIPS WITH INTERN NAMES
    // =========================================================

    @Transactional(readOnly = true)
    public List<SupervisorInternshipResponse>
    getSupervisorInternships() {

        User actor = currentUser();

        if (actor.getRole() != UserRole.SUPERVISOR) {
            throw new AccessDeniedException(
                    "Only supervisors can access this dashboard"
            );
        }

        List<Internship> internships =
                internshipRepository.findBySupervisorId(
                        actor.getId()
                );

        return internships.stream()
                .map(internship -> {

                    User intern = userRepository
                            .findById(internship.getInternId())
                            .orElseThrow(() ->
                                    new IllegalStateException(
                                            "Intern not found for internship "
                                                    + internship.getId()
                                    )
                            );

                    return new SupervisorInternshipResponse(
                            internship.getId(),
                            intern.getId(),
                            intern.getFullName(),
                            internship.getTitle()
                    );
                })
                .toList();
    }

    // =========================================================
    // CHANGE INTERNSHIP STATUS
    // =========================================================

    @Transactional
    public Internship changeInternshipStatus(
            Long internshipId,
            InternshipStatus newStatus
    ) {

        User actor = currentUser();

        if (actor.getRole() != UserRole.ADMIN) {
            throw new AccessDeniedException(
                    "Only organisation administrators can change "
                            + "internship statuses"
            );
        }

        if (internshipId == null || internshipId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid internship ID"
            );
        }

        if (newStatus == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Internship status is required"
            );
        }

        // Lock the internship row until this transaction completes.
        // Logbook mutations must acquire the same lock.

        Internship internship = internshipRepository
                .findByIdForUpdate(internshipId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Internship not found"
                        )
                );

        if (!internship.getOrganisationId().equals(
                actor.getOrganisationId())) {

            throw new AccessDeniedException(
                    "You cannot manage an internship "
                            + "belonging to another organisation"
            );
        }

        if (internship.getStatus() != InternshipStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only active internships can change status"
            );
        }

        if (newStatus != InternshipStatus.COMPLETED &&
                newStatus != InternshipStatus.CANCELLED) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "An active internship can only be "
                            + "completed or cancelled"
            );
        }

        if (newStatus == InternshipStatus.COMPLETED) {

            boolean hasPendingApprovals =
                    logbookEntryRepository
                            .existsByInternshipIdAndStatus(
                                    internshipId,
                                    LogbookStatus.SUBMITTED
                            );

            if (hasPendingApprovals) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "This internship cannot be completed "
                                + "while logbook entries are "
                                + "awaiting supervisor approval"
                );
            }
        }

        internship.setStatus(newStatus);

        return internshipRepository.save(internship);
    }

    // =========================================================
    // GET CURRENT AUTHENTICATED USER
    // =========================================================

    private User currentUser() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null ||
                !authentication.isAuthenticated()) {

            throw new AccessDeniedException(
                    "Authentication required"
            );
        }

        return userRepository
                .findByEmailIgnoreCase(
                        authentication.getName()
                )
                .filter(User::isEnabled)
                .orElseThrow(() ->
                        new AccessDeniedException(
                                "Active user not found"
                        )
                );
    }
}
