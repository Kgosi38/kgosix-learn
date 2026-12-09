
package za.co.kgosix.learn.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import za.co.kgosix.learn.dto.CreateLogbookEntryRequest;
import za.co.kgosix.learn.dto.LogbookAuditEventResponse;
import za.co.kgosix.learn.entity.Internship;
import za.co.kgosix.learn.entity.LogbookAuditEvent;
import za.co.kgosix.learn.entity.LogbookEntry;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.InternshipStatus;
import za.co.kgosix.learn.enums.LogbookAuditAction;
import za.co.kgosix.learn.enums.LogbookStatus;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.repository.InternshipRepository;
import za.co.kgosix.learn.repository.LogbookAuditEventRepository;
import za.co.kgosix.learn.repository.LogbookEntryRepository;
import za.co.kgosix.learn.repository.UserRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class LogbookService {

    private final LogbookEntryRepository logbookEntryRepository;
    private final LogbookAuditEventRepository auditRepository;
    private final InternshipRepository internshipRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public LogbookService(
            LogbookEntryRepository logbookEntryRepository,
            LogbookAuditEventRepository auditRepository,
            InternshipRepository internshipRepository,
            UserRepository userRepository,
            NotificationService notificationService
    ) {
        this.logbookEntryRepository = logbookEntryRepository;
        this.auditRepository = auditRepository;
        this.internshipRepository = internshipRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    // =========================================================
    // CREATE LOGBOOK ENTRY
    // =========================================================

    @Transactional
    public LogbookEntry createEntry(
            CreateLogbookEntryRequest request
    ) {

        User actor = currentUser();

        if (actor.getRole() != UserRole.INTERN) {
            throw new AccessDeniedException(
                    "Only interns can create logbook entries"
            );
        }

        Internship internship = internshipRepository
                .findByIdForUpdate(request.internshipId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Internship not found"
                ));

        if (!internship.getInternId().equals(actor.getId())
                || !internship.getOrganisationId()
                .equals(actor.getOrganisationId())) {

            throw new AccessDeniedException(
                    "You cannot create entries for this internship"
            );
        }

        if (internship.getStatus() != InternshipStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Logbook entries require an active internship"
            );
        }

        LocalDate entryDate = request.entryDate();

        if (entryDate.isBefore(internship.getStartDate())
                || (internship.getEndDate() != null
                && entryDate.isAfter(internship.getEndDate()))) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Entry date must fall within the internship period"
            );
        }

        if (entryDate.isAfter(LocalDate.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Future logbook entries are not allowed"
            );
        }

        validateEntryDetails(
                request.activities(),
                request.hoursWorked()
        );

        if (logbookEntryRepository
                .existsByInternshipIdAndEntryDate(
                        internship.getId(),
                        entryDate
                )) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A logbook entry already exists for this date"
            );
        }

        LogbookEntry entry = new LogbookEntry(
                internship.getId(),
                entryDate,
                request.activities().trim(),
                request.hoursWorked()
        );

        entry = logbookEntryRepository.saveAndFlush(entry);

        recordAudit(
                entry,
                actor,
                LogbookAuditAction.CREATED,
                null,
                null
        );

        return entry;
    }

    // =========================================================
    // VIEW LOGBOOK ENTRIES
    // =========================================================

    @Transactional(readOnly = true)
    public List<LogbookEntry> getEntriesForInternship(
            Long internshipId
    ) {

        User actor = currentUser();

        Internship internship = internshipRepository
                .findById(internshipId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Internship not found"
                ));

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
                    "You cannot view entries for this internship"
            );
        }

        return logbookEntryRepository
                .findByInternshipIdOrderByEntryDateDesc(
                        internshipId
                );
    }

    // =========================================================
    // VIEW LOGBOOK AUDIT HISTORY
    // =========================================================

    @Transactional(readOnly = true)
    public List<LogbookAuditEventResponse> getAuditHistory(
            Long entryId
    ) {

        User actor = currentUser();

        LogbookEntry entry = logbookEntryRepository
                .findById(entryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Logbook entry not found"
                ));

        Internship internship = internshipRepository
                .findById(entry.getInternshipId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Internship not found"
                ));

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
                    "You cannot view this logbook audit history"
            );
        }

        return auditRepository
                .findByLogbookEntryIdOrderByCreatedAtAscIdAsc(
                        entryId
                )
                .stream()
                .map(LogbookAuditEventResponse::fromEntity)
                .toList();
    }

    // =========================================================
    // UPDATE DRAFT OR REJECTED LOGBOOK ENTRY
    // =========================================================

    @Transactional
    public LogbookEntry updateEntry(
            Long entryId,
            String activities,
            BigDecimal hoursWorked,
            Long expectedVersion
    ) {

        User actor = currentUser();

        if (actor.getRole() != UserRole.INTERN) {
            throw new AccessDeniedException(
                    "Only interns can edit logbook entries"
            );
        }

        LogbookEntry entry = logbookEntryRepository
                .findById(entryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Logbook entry not found"
                ));

        Internship internship = internshipRepository
                .findByIdForUpdate(entry.getInternshipId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Internship not found"
                ));

        if (!internship.getInternId().equals(actor.getId())
                || !internship.getOrganisationId()
                .equals(actor.getOrganisationId())) {

            throw new AccessDeniedException(
                    "You cannot edit this logbook entry"
            );
        }

        if (internship.getStatus() != InternshipStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot edit entries for inactive internships"
            );
        }

        if (entry.getStatus() != LogbookStatus.DRAFT
                && entry.getStatus() != LogbookStatus.REJECTED
                && entry.getStatus() != LogbookStatus.HR_REJECTED) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only draft or rejected entries can be edited"
            );
        }

        if (expectedVersion == null
                || expectedVersion < 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A valid logbook version is required"
            );
        }

        if (!expectedVersion.equals(entry.getVersion())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This logbook entry has changed. "
                            + "Reload the latest version before editing."
            );
        }

        validateEntryDetails(activities, hoursWorked);

        LogbookStatus previousStatus = entry.getStatus();

        entry.updateDraft(
                activities.trim(),
                hoursWorked
        );

        entry = logbookEntryRepository.saveAndFlush(entry);

        recordAudit(
                entry,
                actor,
                LogbookAuditAction.UPDATED,
                previousStatus,
                null
        );

        return entry;
    }

    // =========================================================
    // SUBMIT LOGBOOK ENTRY
    // =========================================================

    @Transactional
    public LogbookEntry submitEntry(Long entryId) {

        User actor = currentUser();

        if (actor.getRole() != UserRole.INTERN) {
            throw new AccessDeniedException(
                    "Only interns can submit logbook entries"
            );
        }

        LogbookEntry entry = logbookEntryRepository
                .findById(entryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Logbook entry not found"
                ));

        Internship internship = internshipRepository
                .findByIdForUpdate(entry.getInternshipId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Internship not found"
                ));

        if (!internship.getInternId().equals(actor.getId())
                || !internship.getOrganisationId()
                .equals(actor.getOrganisationId())) {

            throw new AccessDeniedException(
                    "You cannot submit this logbook entry"
            );
        }

        if (internship.getStatus() != InternshipStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot submit entries for inactive internships"
            );
        }

        if (entry.getStatus() != LogbookStatus.DRAFT) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only draft entries can be submitted"
            );
        }

        LogbookStatus previousStatus = entry.getStatus();

        entry.submit();

        entry = logbookEntryRepository.saveAndFlush(entry);

        recordAudit(
                entry,
                actor,
                LogbookAuditAction.SUBMITTED,
                previousStatus,
                null
        );

        // Notify the assigned supervisor.
        notificationService.createNotification(
                internship.getSupervisorId(),
                "LOGBOOK_SUBMITTED",
                "New logbook awaiting approval",
                "An intern submitted a logbook entry for "
                        + entry.getEntryDate()
                        + ". Please review it.",
                entry.getId()
        );

        return entry;
    }

    // =========================================================
    // APPROVE LOGBOOK ENTRY
    // =========================================================

    @Transactional
    public LogbookEntry approveEntry(Long entryId) {

        User supervisor = currentUser();

        if (supervisor.getRole() != UserRole.SUPERVISOR) {
            throw new AccessDeniedException(
                    "Only supervisors can approve logbook entries"
            );
        }

        LogbookEntry entry = logbookEntryRepository
                .findById(entryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Logbook entry not found"
                ));

        validateAssignedSupervisor(supervisor, entry);

        if (entry.getStatus() != LogbookStatus.SUBMITTED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only submitted entries can be approved"
            );
        }

        LogbookStatus previousStatus = entry.getStatus();

        entry.approve();

        entry = logbookEntryRepository.saveAndFlush(entry);

        recordAudit(
                entry,
                supervisor,
                LogbookAuditAction.APPROVED,
                previousStatus,
                null
        );

        Internship internship = internshipRepository
                .findById(entry.getInternshipId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Internship not found"
                ));

        // Notify the intern.
        notificationService.createNotification(
                internship.getInternId(),
                "LOGBOOK_APPROVED",
                "Logbook approved",
                "Your logbook entry for "
                        + entry.getEntryDate()
                        + " has been approved.",
                entry.getId()
        );

        return entry;
    }

    // =========================================================
    // REJECT LOGBOOK ENTRY
    // =========================================================

    @Transactional
    public LogbookEntry rejectEntry(
            Long entryId,
            String feedback
    ) {

        User supervisor = currentUser();

        if (supervisor.getRole() != UserRole.SUPERVISOR) {
            throw new AccessDeniedException(
                    "Only supervisors can reject logbook entries"
            );
        }

        LogbookEntry entry = logbookEntryRepository
                .findById(entryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Logbook entry not found"
                ));

        validateAssignedSupervisor(supervisor, entry);

        if (entry.getStatus() != LogbookStatus.SUBMITTED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only submitted entries can be rejected"
            );
        }

        if (feedback == null || feedback.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Rejection feedback is required"
            );
        }

        if (feedback.length() > 10000) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Rejection feedback is too long"
            );
        }

        LogbookStatus previousStatus = entry.getStatus();

        entry.reject(feedback);

        entry = logbookEntryRepository.saveAndFlush(entry);

        recordAudit(
                entry,
                supervisor,
                LogbookAuditAction.REJECTED,
                previousStatus,
                feedback
        );

        Internship internship = internshipRepository
                .findById(entry.getInternshipId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Internship not found"
                ));

        // Notify the intern.
        notificationService.createNotification(
                internship.getInternId(),
                "LOGBOOK_REJECTED",
                "Logbook needs changes",
                "Your logbook entry for "
                        + entry.getEntryDate()
                        + " was rejected. Review the supervisor's feedback.",
                entry.getId()
        );

        return entry;
    }

    // =========================================================
    // RECORD AUDIT EVENT
    // =========================================================

    private void recordAudit(
            LogbookEntry entry,
            User actor,
            LogbookAuditAction action,
            LogbookStatus previousStatus,
            String feedback
    ) {

        LogbookAuditEvent auditEvent = new LogbookAuditEvent(
                entry.getId(),
                actor.getId(),
                action,
                previousStatus,
                entry.getStatus(),
                entry.getVersion(),
                feedback
        );

        auditRepository.save(auditEvent);
    }

    // =========================================================
    // VALIDATE LOGBOOK ENTRY DETAILS
    // =========================================================

    private void validateEntryDetails(
            String activities,
            BigDecimal hoursWorked
    ) {

        if (activities == null
                || activities.isBlank()
                || activities.length() > 10000
                || hoursWorked == null
                || hoursWorked.signum() <= 0
                || hoursWorked.compareTo(
                new BigDecimal("24.00")
        ) > 0
                || hoursWorked.scale() > 2) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid logbook entry details"
            );
        }
    }

    // =========================================================
    // VERIFY SUPERVISOR ASSIGNMENT
    // =========================================================

    private void validateAssignedSupervisor(
            User supervisor,
            LogbookEntry entry
    ) {

        Internship internship = internshipRepository
                .findById(entry.getInternshipId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Internship not found"
                ));

        if (!internship.getSupervisorId()
                .equals(supervisor.getId())
                || !internship.getOrganisationId()
                .equals(supervisor.getOrganisationId())) {

            throw new AccessDeniedException(
                    "You are not assigned to supervise this internship"
            );
        }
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
