
package za.co.kgosix.learn.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import za.co.kgosix.learn.dto.InternshipHoursSummaryResponse;
import za.co.kgosix.learn.entity.Internship;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.InternshipProgressStatus;
import za.co.kgosix.learn.enums.LogbookStatus;
import za.co.kgosix.learn.repository.InternshipRepository;
import za.co.kgosix.learn.repository.LogbookEntryRepository;
import za.co.kgosix.learn.repository.UserRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class InternshipHoursService {

    private static final BigDecimal ZERO =
            new BigDecimal("0.00");

    private static final BigDecimal ONE_HUNDRED =
            new BigDecimal("100");

    private final InternshipRepository internshipRepository;
    private final LogbookEntryRepository logbookEntryRepository;
    private final UserRepository userRepository;

    public InternshipHoursService(
            InternshipRepository internshipRepository,
            LogbookEntryRepository logbookEntryRepository,
            UserRepository userRepository
    ) {
        this.internshipRepository = internshipRepository;
        this.logbookEntryRepository = logbookEntryRepository;
        this.userRepository = userRepository;
    }

    // =========================================================
    // CALCULATE INTERNSHIP HOURS SUMMARY
    // =========================================================

    @Transactional(readOnly = true)
    public InternshipHoursSummaryResponse getHoursSummary(
            Long internshipId
    ) {

        User actor = currentUser();

        Internship internship = internshipRepository
                .findById(internshipId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Internship not found"
                ));

        // Verify permissions before querying logbook totals.

        boolean allowed = switch (actor.getRole()) {

            case PLATFORM_ADMIN -> true;

            case ADMIN, HR -> internship.getOrganisationId()
                    .equals(actor.getOrganisationId());

            case SUPERVISOR -> internship.getSupervisorId()
                    .equals(actor.getId())
                    && internship.getOrganisationId()
                    .equals(actor.getOrganisationId());

            case INTERN -> internship.getInternId()
                    .equals(actor.getId())
                    && internship.getOrganisationId()
                    .equals(actor.getOrganisationId());
        };

        if (!allowed) {
            throw new AccessDeniedException(
                    "You cannot view hours for this internship"
            );
        }

        // Calculate totals for each logbook status.

        BigDecimal approvedHours = totalHours(
                internshipId,
                LogbookStatus.APPROVED
        );

        BigDecimal pendingHours = totalHours(
                internshipId,
                LogbookStatus.SUBMITTED
        );

        BigDecimal draftHours = totalHours(
                internshipId,
                LogbookStatus.DRAFT
        );

        BigDecimal rejectedHours = totalHours(
                internshipId,
                LogbookStatus.REJECTED
        ).add(totalHours(internshipId, LogbookStatus.HR_REJECTED));

        BigDecimal requiredHours = internship.getRequiredHours();

        BigDecimal remainingHours = null;
        BigDecimal completionPercentage = null;

        // Calculate progress only when a target exists.

        if (requiredHours != null
                && requiredHours.signum() > 0) {

            remainingHours = requiredHours
                    .subtract(approvedHours)
                    .max(ZERO)
                    .setScale(2, RoundingMode.HALF_UP);

            completionPercentage = approvedHours
                    .multiply(ONE_HUNDRED)
                    .divide(
                            requiredHours,
                            2,
                            RoundingMode.HALF_UP
                    )
                    .min(ONE_HUNDRED);
        }

        // Determine progress status from approved hours.

        InternshipProgressStatus progressStatus;

        if (requiredHours == null
                || requiredHours.signum() <= 0) {

            progressStatus =
                    InternshipProgressStatus.NOT_CONFIGURED;

        } else if (approvedHours.signum() == 0) {

            progressStatus =
                    InternshipProgressStatus.NOT_STARTED;

        } else if (approvedHours.compareTo(requiredHours) >= 0) {

            progressStatus =
                    InternshipProgressStatus.COMPLETED;

        } else {

            progressStatus =
                    InternshipProgressStatus.IN_PROGRESS;
        }

        return new InternshipHoursSummaryResponse(
                internshipId,
                requiredHours,
                approvedHours,
                pendingHours,
                draftHours,
                rejectedHours,
                remainingHours,
                completionPercentage,
                progressStatus
        );
    }

    // =========================================================
    // SUM HOURS FOR A PARTICULAR STATUS
    // =========================================================

    private BigDecimal totalHours(
            Long internshipId,
            LogbookStatus status
    ) {

        BigDecimal result = logbookEntryRepository
                .sumHoursByInternshipIdAndStatus(
                        internshipId,
                        status
                );

        return result == null
                ? ZERO
                : result.setScale(2, RoundingMode.HALF_UP);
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
                .findByEmailIgnoreCase(authentication.getName())
                .filter(User::isEnabled)
                .orElseThrow(() -> new AccessDeniedException(
                        "Active user not found"
                ));
    }
}
