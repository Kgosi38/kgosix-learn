
package za.co.kgosix.learn.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import za.co.kgosix.learn.dto.InternshipHoursSummaryResponse;
import za.co.kgosix.learn.dto.InternshipProgressDashboardResponse;
import za.co.kgosix.learn.entity.Internship;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.repository.InternshipRepository;
import za.co.kgosix.learn.repository.UserRepository;

import java.util.List;

@Service
public class InternshipProgressDashboardService {

    private final InternshipRepository internshipRepository;
    private final UserRepository userRepository;
    private final InternshipHoursService internshipHoursService;

    public InternshipProgressDashboardService(
            InternshipRepository internshipRepository,
            UserRepository userRepository,
            InternshipHoursService internshipHoursService
    ) {
        this.internshipRepository = internshipRepository;
        this.userRepository = userRepository;
        this.internshipHoursService = internshipHoursService;
    }

    // =========================================================
    // GET ORGANISATION INTERNSHIP PROGRESS DASHBOARD
    // =========================================================

    @Transactional(readOnly = true)
    public List<InternshipProgressDashboardResponse>
    getProgressDashboard() {

        User actor = currentUser();

        // Only organisation administrators may access
        // this dashboard.
        if (actor.getRole() != UserRole.ADMIN) {
            throw new AccessDeniedException(
                    "Only organisation administrators can view "
                            + "the internship progress dashboard"
            );
        }

        Long organisationId = actor.getOrganisationId();

        if (organisationId == null) {
            throw new AccessDeniedException(
                    "Administrator is not assigned to an organisation"
            );
        }

        // Fetch only internships from the authenticated
        // administrator's organisation.
        List<Internship> internships =
                internshipRepository.findByOrganisationId(
                        organisationId
                );

        return internships.stream()
                .map(this::buildDashboardResponse)
                .toList();
    }

    // =========================================================
    // BUILD DASHBOARD RESPONSE
    // =========================================================

    private InternshipProgressDashboardResponse
    buildDashboardResponse(Internship internship) {

        // Reuse existing, tested calculations and
        // access-control checks.
        InternshipHoursSummaryResponse hoursSummary =
                internshipHoursService.getHoursSummary(
                        internship.getId()
                );

        User intern = userRepository
                .findById(internship.getInternId())
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Intern not found for internship "
                                        + internship.getId()
                        )
                );

        User supervisor = userRepository
                .findById(internship.getSupervisorId())
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Supervisor not found for internship "
                                        + internship.getId()
                        )
                );

        return new InternshipProgressDashboardResponse(
                internship.getId(),
                internship.getOrganisationId(),
                intern.getId(),
                intern.getFullName(),
                supervisor.getId(),
                supervisor.getFullName(),
                internship.getTitle(),
                internship.getStartDate(),
                internship.getEndDate(),
                hoursSummary.requiredHours(),
                hoursSummary.approvedHours(),
                hoursSummary.pendingHours(),
                hoursSummary.remainingHours(),
                hoursSummary.completionPercentage(),
                hoursSummary.progressStatus()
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
                || !authentication.isAuthenticated()) {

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
