
package za.co.kgosix.learn.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import za.co.kgosix.learn.dto.CreateInternshipRequest;
import za.co.kgosix.learn.entity.Internship;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.repository.InternshipRepository;
import za.co.kgosix.learn.repository.OrganisationRepository;
import za.co.kgosix.learn.repository.UserRepository;

import java.util.List;

@Service
public class InternshipService {

    private final InternshipRepository internshipRepository;
    private final OrganisationRepository organisationRepository;
    private final UserRepository userRepository;

    public InternshipService(
            InternshipRepository internshipRepository,
            OrganisationRepository organisationRepository,
            UserRepository userRepository
    ) {
        this.internshipRepository = internshipRepository;
        this.organisationRepository = organisationRepository;
        this.userRepository = userRepository;
    }

    // =========================================================
    // CREATE INTERNSHIP
    // =========================================================

    @Transactional
    public Internship createInternship(
            CreateInternshipRequest request
    ) {

        User actor = currentUser();

        // Only platform admins and organisation admins
        // can create internships.
        if (actor.getRole() != UserRole.PLATFORM_ADMIN) {

            if (actor.getRole() != UserRole.ADMIN ||
                    !request.organisationId().equals(
                            actor.getOrganisationId())) {

                throw new AccessDeniedException(
                        "Not authorised for this organisation"
                );
            }
        }

        // Verify that the organisation exists.
        if (!organisationRepository.existsById(
                request.organisationId())) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Organisation not found"
            );
        }

        // Find the intern.
        User intern = userRepository
                .findById(request.internId())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Intern not found"
                        )
                );

        // Find the supervisor.
        User supervisor = userRepository
                .findById(request.supervisorId())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Supervisor not found"
                        )
                );

        // Both accounts must be enabled.
        if (!intern.isEnabled() ||
                !supervisor.isEnabled()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Assigned users must be enabled"
            );
        }

        // Validate user roles.
        if (intern.getRole() != UserRole.INTERN ||
                supervisor.getRole() != UserRole.SUPERVISOR) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid intern or supervisor role"
            );
        }

        // Prevent cross-organisation assignments.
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

        // Validate internship dates.
        if (request.endDate() != null &&
                request.endDate().isBefore(
                        request.startDate())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "End date cannot be before start date"
            );
        }

        // Create the internship, including its optional
        // required hours target.
        Internship internship = new Internship(
                request.organisationId(),
                intern.getId(),
                supervisor.getId(),
                request.title().trim(),
                request.startDate(),
                request.endDate(),
                request.requiredHours()
        );

        // Save to PostgreSQL.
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

            case ADMIN ->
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
