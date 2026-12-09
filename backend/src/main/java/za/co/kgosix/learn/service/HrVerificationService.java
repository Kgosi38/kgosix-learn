package za.co.kgosix.learn.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import za.co.kgosix.learn.dto.HrPendingEntryResponse;
import za.co.kgosix.learn.dto.HrReviewRequest;
import za.co.kgosix.learn.dto.HrReviewResponse;
import za.co.kgosix.learn.entity.Internship;
import za.co.kgosix.learn.entity.LogbookEntry;
import za.co.kgosix.learn.entity.LogbookHrReview;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.HrReviewDecision;
import za.co.kgosix.learn.enums.LogbookStatus;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.repository.InternshipRepository;
import za.co.kgosix.learn.repository.LogbookEntryRepository;
import za.co.kgosix.learn.repository.LogbookHrReviewRepository;
import za.co.kgosix.learn.repository.LogbookAuditEventRepository;
import za.co.kgosix.learn.entity.LogbookAuditEvent;
import za.co.kgosix.learn.enums.LogbookAuditAction;
import za.co.kgosix.learn.repository.UserRepository;

@Service
public class HrVerificationService {

    private final UserRepository users;
    private final InternshipRepository internships;
    private final LogbookEntryRepository entries;
    private final LogbookHrReviewRepository reviews;
    private final LogbookAuditEventRepository auditEvents;
    private final NotificationService notifications;

    public HrVerificationService(
            UserRepository users,
            InternshipRepository internships,
            LogbookEntryRepository entries,
            LogbookHrReviewRepository reviews,
            LogbookAuditEventRepository auditEvents,
            NotificationService notifications
    ) {
        this.users = users;
        this.internships = internships;
        this.entries = entries;
        this.reviews = reviews;
        this.auditEvents = auditEvents;
        this.notifications = notifications;
    }

    @Transactional(readOnly = true)
    public List<HrPendingEntryResponse> pending() {
        User reviewer = currentUser();
        requireHr(reviewer);

        List<Internship> organisationInternships = internships
                .findByOrganisationId(reviewer.getOrganisationId());
        if (organisationInternships.isEmpty()) {
            return List.of();
        }

        List<Long> internshipIds = organisationInternships.stream()
                .map(Internship::getId)
                .toList();
        List<LogbookEntry> approvedEntries = entries
                .findByInternshipIdInAndStatusOrderByEntryDateDesc(
                        internshipIds,
                        LogbookStatus.APPROVED
                );
        if (approvedEntries.isEmpty()) {
            return List.of();
        }

        List<Long> entryIds = approvedEntries.stream()
                .map(LogbookEntry::getId)
                .toList();
        java.util.Map<Long, LogbookHrReview> latestReviews = new java.util.HashMap<>();
        for (LogbookHrReview review : reviews
                .findByLogbookEntryIdInOrderByCreatedAtDescIdDesc(entryIds)) {
            latestReviews.putIfAbsent(review.getLogbookEntryId(), review);
        }

        java.util.Map<Long, Internship> internshipById = organisationInternships
                .stream()
                .collect(java.util.stream.Collectors.toMap(
                        Internship::getId,
                        internship -> internship
                ));
        java.util.Map<Long, String> internNames = users
                .findAllById(organisationInternships.stream()
                        .map(Internship::getInternId)
                        .distinct()
                        .toList())
                .stream()
                .collect(java.util.stream.Collectors.toMap(
                        User::getId,
                        User::getFullName
                ));

        List<HrPendingEntryResponse> pending = new ArrayList<>();
        for (LogbookEntry entry : approvedEntries) {
            LogbookHrReview latest = latestReviews.get(entry.getId());
            if (latest != null && latest.getDecision() == HrReviewDecision.VERIFIED) {
                continue;
            }

            Internship internship = internshipById.get(entry.getInternshipId());
            pending.add(new HrPendingEntryResponse(
                    entry.getId(),
                    internship.getId(),
                    internship.getTitle(),
                    internship.getInternId(),
                    internNames.getOrDefault(internship.getInternId(), "Unknown"),
                    entry.getEntryDate(),
                    entry.getActivities(),
                    entry.getHoursWorked()
            ));
        }

        return pending;
    }

    @Transactional
    public HrReviewResponse review(
            Long entryId,
            HrReviewRequest request
    ) {
        User reviewer = currentUser();
        requireHr(reviewer);

        LogbookEntry entry = entries.findByIdForUpdate(entryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Logbook entry not found"
                ));

        if (entry.getStatus() != LogbookStatus.APPROVED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only supervisor-approved entries can be HR reviewed"
            );
        }

        Internship internship = internships.findById(entry.getInternshipId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Internship not found"
                ));

        if (!Objects.equals(
                internship.getOrganisationId(),
                reviewer.getOrganisationId()
        )) {
            throw new AccessDeniedException(
                    "This entry belongs to another organisation"
            );
        }

        if (Objects.equals(internship.getInternId(), reviewer.getId())
                || Objects.equals(internship.getSupervisorId(), reviewer.getId())) {
            throw new AccessDeniedException(
                    "HR verification must be independent of the intern and supervisor"
            );
        }

        if (request.decision() == HrReviewDecision.REJECTED
                && (request.feedback() == null || request.feedback().isBlank())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A reason is required when rejecting verification"
            );
        }

        Optional<LogbookHrReview> latest = reviews
                .findFirstByLogbookEntryIdOrderByCreatedAtDescIdDesc(entryId);

        if (latest.isPresent()
                && latest.get().getDecision() == HrReviewDecision.VERIFIED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This entry has already been HR verified"
            );
        }

        Long supersedesReviewId = latest
                .map(LogbookHrReview::getId)
                .orElse(null);

        String feedback = request.feedback() == null
                ? null
                : request.feedback().trim();

        LogbookHrReview saved = reviews.save(new LogbookHrReview(
                entryId,
                reviewer.getId(),
                request.decision(),
                feedback,
                supersedesReviewId
        ));

        if (request.decision() == HrReviewDecision.REJECTED) {
            entry.rejectHrReview(feedback);
            LogbookEntry updatedEntry = entries.saveAndFlush(entry);
            long version = updatedEntry.getVersion() == null
                    ? 0L
                    : updatedEntry.getVersion();
            auditEvents.save(new LogbookAuditEvent(
                    entryId,
                    reviewer.getId(),
                    LogbookAuditAction.HR_REJECTED,
                    LogbookStatus.APPROVED,
                    LogbookStatus.HR_REJECTED,
                    version,
                    feedback
            ));
            notifications.createNotification(
                    internship.getInternId(),
                    "HR_LOGBOOK_REJECTED",
                    "HR verification needs changes",
                    "HR requested changes to your logbook entry for "
                            + entry.getEntryDate() + ". " + feedback,
                    entryId
            );
            notifications.createNotification(
                    internship.getSupervisorId(),
                    "HR_LOGBOOK_REJECTED",
                    "HR requested logbook changes",
                    "HR requested changes to the logbook entry for "
                            + entry.getEntryDate() + ". The intern has been notified.",
                    entryId
            );
        } else {
            notifications.createNotification(
                    internship.getInternId(),
                    "HR_LOGBOOK_VERIFIED",
                    "Logbook independently verified",
                    "HR has independently verified your logbook entry for "
                            + entry.getEntryDate() + ".",
                    entryId
            );
        }

        return HrReviewResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<HrReviewResponse> history(Long entryId) {
        User actor = currentUser();

        LogbookEntry entry = entries.findById(entryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Logbook entry not found"
                ));

        Internship internship = internships.findById(entry.getInternshipId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Internship not found"
                ));

        boolean platformAdministrator = actor.getRole() == UserRole.PLATFORM_ADMIN;
        boolean sameOrganisation = Objects.equals(
                internship.getOrganisationId(),
                actor.getOrganisationId()
        );
        boolean organisationReviewer = actor.getRole() == UserRole.HR
                || actor.getRole() == UserRole.ADMIN;
        boolean assignedParticipant = Objects.equals(
                internship.getInternId(), actor.getId()
        ) || Objects.equals(internship.getSupervisorId(), actor.getId());

        if (!platformAdministrator
                && (!sameOrganisation || (!organisationReviewer && !assignedParticipant))) {
            throw new AccessDeniedException(
                    "You cannot view this review history"
            );
        }

        return reviews.findByLogbookEntryIdOrderByCreatedAtAscIdAsc(entryId)
                .stream()
                .map(HrReviewResponse::from)
                .toList();
    }

    private User currentUser() {
        Authentication authentication = SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Authentication required");
        }

        return users.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException("User not found"));
    }

    private void requireHr(User user) {
        if (user.getRole() != UserRole.HR || user.getOrganisationId() == null) {
            throw new AccessDeniedException(
                    "Organisation HR access required"
            );
        }
    }
}
