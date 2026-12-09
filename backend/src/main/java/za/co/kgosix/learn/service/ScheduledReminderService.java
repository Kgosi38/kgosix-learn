
package za.co.kgosix.learn.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import za.co.kgosix.learn.entity.Internship;
import za.co.kgosix.learn.entity.LogbookEntry;
import za.co.kgosix.learn.enums.InternshipStatus;
import za.co.kgosix.learn.enums.LogbookStatus;
import za.co.kgosix.learn.repository.InternshipRepository;
import za.co.kgosix.learn.repository.LogbookEntryRepository;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
public class ScheduledReminderService {

    private static final Logger logger =
            LoggerFactory.getLogger(ScheduledReminderService.class);

    private static final ZoneId SOUTH_AFRICA =
            ZoneId.of("Africa/Johannesburg");

    private final InternshipRepository internshipRepository;
    private final LogbookEntryRepository logbookEntryRepository;
    private final ReminderNotificationService reminderNotificationService;

    public ScheduledReminderService(
            InternshipRepository internshipRepository,
            LogbookEntryRepository logbookEntryRepository,
            ReminderNotificationService reminderNotificationService
    ) {
        this.internshipRepository = internshipRepository;
        this.logbookEntryRepository = logbookEntryRepository;
        this.reminderNotificationService = reminderNotificationService;
    }

    // =========================================================
    // RUN EVERY WEEKDAY AT 08:00 SOUTH AFRICAN TIME
    // =========================================================

    @Scheduled(
            cron = "0 0 8 * * MON-FRI",
            zone = "Africa/Johannesburg"
    )
    public void runScheduledReminders() {

        LocalDate today = LocalDate.now(SOUTH_AFRICA);

        logger.info(
                "Starting WorkTrail reminder checks for {}",
                today
        );

        List<Internship> activeInternships =
                internshipRepository.findActiveInternshipsForReminders(
                        InternshipStatus.ACTIVE,
                        today
                );

        for (Internship internship : activeInternships) {
            try {
                checkInternReminders(internship, today);
                checkSupervisorReminders(internship);
            } catch (Exception exception) {
                logger.error(
                        "Reminder check failed for internship {}",
                        internship.getId(),
                        exception
                );
            }
        }

        logger.info("WorkTrail reminder checks completed");
    }

    // =========================================================
    // CHECK INTERN REMINDERS
    // =========================================================

    private void checkInternReminders(
            Internship internship,
            LocalDate today
    ) {

        LocalDate previousWorkingDay =
                getPreviousWorkingDay(today);

        if (previousWorkingDay.isBefore(internship.getStartDate())) {
            return;
        }

        if (internship.getEndDate() != null
                && previousWorkingDay.isAfter(internship.getEndDate())) {
            return;
        }

        LogbookEntry entry = logbookEntryRepository
                .findByInternshipIdAndEntryDate(
                        internship.getId(),
                        previousWorkingDay
                )
                .orElse(null);

        if (entry == null) {

            reminderNotificationService.createReminderIfAbsent(
                    internship.getId(),
                    internship.getInternId(),
                    "MISSING_LOGBOOK",
                    previousWorkingDay.toString(),
                    "Missing logbook entry",
                    "You have not recorded a logbook entry for "
                            + previousWorkingDay
                            + " in your internship: "
                            + internship.getTitle(),
                    null
            );

            return;
        }

        if (entry.getStatus() == LogbookStatus.DRAFT) {

            reminderNotificationService.createReminderIfAbsent(
                    internship.getId(),
                    internship.getInternId(),
                    "DRAFT_LOGBOOK",
                    entry.getId() + "-" + today,
                    "Logbook awaiting submission",
                    "Your logbook entry for "
                            + entry.getEntryDate()
                            + " is still a draft. Please submit it for approval.",
                    entry.getId()
            );
        }

        if (entry.getStatus() == LogbookStatus.REJECTED) {

            reminderNotificationService.createReminderIfAbsent(
                    internship.getId(),
                    internship.getInternId(),
                    "REJECTED_LOGBOOK",
                    entry.getId() + "-" + today,
                    "Logbook corrections required",
                    "Your logbook entry for "
                            + entry.getEntryDate()
                            + " was rejected. Please review the supervisor's feedback.",
                    entry.getId()
            );
        }

        if (entry.getStatus() == LogbookStatus.HR_REJECTED) {
            reminderNotificationService.createReminderIfAbsent(
                    internship.getId(),
                    internship.getInternId(),
                    "HR_REJECTED_LOGBOOK",
                    entry.getId() + "-" + today,
                    "HR verification changes required",
                    "HR requested changes to your logbook entry for "
                            + entry.getEntryDate()
                            + ". Open the HR verification history to review the feedback.",
                    entry.getId()
            );
        }
    }

    // =========================================================
    // CHECK SUPERVISOR REMINDERS
    // =========================================================

    private void checkSupervisorReminders(
            Internship internship
    ) {

        OffsetDateTime cutoff =
                OffsetDateTime.now(SOUTH_AFRICA).minusHours(48);

        List<LogbookEntry> overdueEntries =
                logbookEntryRepository.findEntriesAwaitingApprovalSince(
                        LogbookStatus.SUBMITTED,
                        cutoff
                );

        for (LogbookEntry entry : overdueEntries) {

            if (!entry.getInternshipId().equals(internship.getId())) {
                continue;
            }

            reminderNotificationService.createReminderIfAbsent(
                    internship.getId(),
                    internship.getSupervisorId(),
                    "APPROVAL_OVERDUE",
                    entry.getId() + "-"
                            + entry.getSubmittedAt(),
                    "Logbook approval overdue",
                    "A logbook entry dated "
                            + entry.getEntryDate()
                            + " has been awaiting your approval for more than 48 hours.",
                    entry.getId()
            );
        }
    }

    // =========================================================
    // FIND PREVIOUS WORKING DAY
    // =========================================================

    private LocalDate getPreviousWorkingDay(LocalDate today) {

        LocalDate previousDay = today.minusDays(1);

        while (previousDay.getDayOfWeek() == DayOfWeek.SATURDAY
                || previousDay.getDayOfWeek() == DayOfWeek.SUNDAY) {

            previousDay = previousDay.minusDays(1);
        }

        return previousDay;
    }
}
