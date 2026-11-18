
package za.co.kgosix.learn.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ScheduledReminderServiceTest {

    private static final ZoneId SOUTH_AFRICA =
            ZoneId.of("Africa/Johannesburg");

    private InternshipRepository internshipRepository;
    private LogbookEntryRepository logbookEntryRepository;
    private ReminderNotificationService reminderNotificationService;
    private ScheduledReminderService scheduledReminderService;

    private LocalDate today;
    private LocalDate previousWorkingDay;
    private Internship internship;

    @BeforeEach
    void setUp() {
        internshipRepository = mock(InternshipRepository.class);
        logbookEntryRepository = mock(LogbookEntryRepository.class);
        reminderNotificationService =
                mock(ReminderNotificationService.class);

        scheduledReminderService = new ScheduledReminderService(
                internshipRepository,
                logbookEntryRepository,
                reminderNotificationService
        );

        today = LocalDate.now(SOUTH_AFRICA);
        previousWorkingDay = today.minusDays(1);

        while (previousWorkingDay.getDayOfWeek() == DayOfWeek.SATURDAY
                || previousWorkingDay.getDayOfWeek() == DayOfWeek.SUNDAY) {
            previousWorkingDay = previousWorkingDay.minusDays(1);
        }

        internship = mock(Internship.class);

        when(internship.getId()).thenReturn(1L);
        when(internship.getInternId()).thenReturn(2L);
        when(internship.getSupervisorId()).thenReturn(3L);
        when(internship.getStartDate())
                .thenReturn(previousWorkingDay.minusDays(10));
        when(internship.getEndDate()).thenReturn(null);
        when(internship.getTitle())
                .thenReturn("Software Development Internship");

        when(internshipRepository.findActiveInternshipsForReminders(
                eq(InternshipStatus.ACTIVE),
                eq(today)
        )).thenReturn(List.of(internship));

        when(logbookEntryRepository.findEntriesAwaitingApprovalSince(
                eq(LogbookStatus.SUBMITTED),
                any(OffsetDateTime.class)
        )).thenReturn(List.of());
    }

    @Test
    void shouldCreateMissingLogbookReminder() {
        when(logbookEntryRepository.findByInternshipIdAndEntryDate(
                1L, previousWorkingDay
        )).thenReturn(Optional.empty());

        scheduledReminderService.runScheduledReminders();

        verify(reminderNotificationService).createReminderIfAbsent(
                eq(1L),
                eq(2L),
                eq("MISSING_LOGBOOK"),
                eq(previousWorkingDay.toString()),
                eq("Missing logbook entry"),
                contains(previousWorkingDay.toString()),
                isNull()
        );
    }

    @Test
    void shouldCreateDraftLogbookReminder() {
        LogbookEntry entry = mock(LogbookEntry.class);

        when(entry.getId()).thenReturn(10L);
        when(entry.getStatus()).thenReturn(LogbookStatus.DRAFT);
        when(entry.getEntryDate()).thenReturn(previousWorkingDay);

        when(logbookEntryRepository.findByInternshipIdAndEntryDate(
                1L, previousWorkingDay
        )).thenReturn(Optional.of(entry));

        scheduledReminderService.runScheduledReminders();

        verify(reminderNotificationService).createReminderIfAbsent(
                eq(1L),
                eq(2L),
                eq("DRAFT_LOGBOOK"),
                eq("10-" + today),
                eq("Logbook awaiting submission"),
                contains("still a draft"),
                eq(10L)
        );
    }

    @Test
    void shouldCreateRejectedLogbookReminder() {
        LogbookEntry entry = mock(LogbookEntry.class);

        when(entry.getId()).thenReturn(11L);
        when(entry.getStatus()).thenReturn(LogbookStatus.REJECTED);
        when(entry.getEntryDate()).thenReturn(previousWorkingDay);

        when(logbookEntryRepository.findByInternshipIdAndEntryDate(
                1L, previousWorkingDay
        )).thenReturn(Optional.of(entry));

        scheduledReminderService.runScheduledReminders();

        verify(reminderNotificationService).createReminderIfAbsent(
                eq(1L),
                eq(2L),
                eq("REJECTED_LOGBOOK"),
                eq("11-" + today),
                eq("Logbook corrections required"),
                contains("was rejected"),
                eq(11L)
        );
    }

    @Test
    void shouldCreateOverdueApprovalReminder() {
        LogbookEntry entry = mock(LogbookEntry.class);

        when(entry.getId()).thenReturn(12L);
        when(entry.getInternshipId()).thenReturn(1L);
        when(entry.getEntryDate()).thenReturn(previousWorkingDay);
        when(entry.getSubmittedAt()).thenReturn(
                OffsetDateTime.now(SOUTH_AFRICA).minusHours(72)
        );

        when(logbookEntryRepository.findByInternshipIdAndEntryDate(
                1L, previousWorkingDay
        )).thenReturn(Optional.of(entry));

        when(logbookEntryRepository.findEntriesAwaitingApprovalSince(
                eq(LogbookStatus.SUBMITTED),
                any(OffsetDateTime.class)
        )).thenReturn(List.of(entry));

        scheduledReminderService.runScheduledReminders();

        verify(reminderNotificationService).createReminderIfAbsent(
                eq(1L),
                eq(3L),
                eq("APPROVAL_OVERDUE"),
                anyString(),
                eq("Logbook approval overdue"),
                contains("more than 48 hours"),
                eq(12L)
        );
    }

    @Test
    void shouldNotRemindForApprovedEntry() {
        LogbookEntry entry = mock(LogbookEntry.class);

        when(entry.getStatus()).thenReturn(LogbookStatus.APPROVED);

        when(logbookEntryRepository.findByInternshipIdAndEntryDate(
                1L, previousWorkingDay
        )).thenReturn(Optional.of(entry));

        scheduledReminderService.runScheduledReminders();

        verifyNoInteractions(reminderNotificationService);
    }

    @Test
    void shouldNotRemindBeforeInternshipStart() {
        when(internship.getStartDate()).thenReturn(today);

        scheduledReminderService.runScheduledReminders();

        verifyNoInteractions(reminderNotificationService);
    }

    @Test
    void shouldNotRemindWhenNoActiveInternships() {
        when(internshipRepository.findActiveInternshipsForReminders(
                eq(InternshipStatus.ACTIVE),
                eq(today)
        )).thenReturn(List.of());

        scheduledReminderService.runScheduledReminders();

        verifyNoInteractions(reminderNotificationService);
    }

    @Test
    void shouldIgnoreOverdueEntriesFromOtherInternships() {
        LogbookEntry entry = mock(LogbookEntry.class);

        when(entry.getInternshipId()).thenReturn(99L);

        when(logbookEntryRepository.findByInternshipIdAndEntryDate(
                1L, previousWorkingDay
        )).thenReturn(Optional.of(entry));

        when(logbookEntryRepository.findEntriesAwaitingApprovalSince(
                eq(LogbookStatus.SUBMITTED),
                any(OffsetDateTime.class)
        )).thenReturn(List.of(entry));

        scheduledReminderService.runScheduledReminders();

        verifyNoInteractions(reminderNotificationService);
    }

    @Test
    void shouldNotRemindAfterInternshipEndDate() {
        when(internship.getEndDate())
                .thenReturn(previousWorkingDay.minusDays(1));

        scheduledReminderService.runScheduledReminders();

        verifyNoInteractions(reminderNotificationService);
    }

    @Test
    void shouldNotRemindInternForSubmittedEntry() {
        LogbookEntry entry = mock(LogbookEntry.class);

        when(entry.getStatus()).thenReturn(LogbookStatus.SUBMITTED);

        when(logbookEntryRepository.findByInternshipIdAndEntryDate(
                1L, previousWorkingDay
        )).thenReturn(Optional.of(entry));

        scheduledReminderService.runScheduledReminders();

        verifyNoInteractions(reminderNotificationService);
    }

    @Test
    void shouldNotCreateApprovalReminderWhenNoEntriesAreOverdue() {
        LogbookEntry entry = mock(LogbookEntry.class);

        when(entry.getStatus()).thenReturn(LogbookStatus.APPROVED);

        when(logbookEntryRepository.findByInternshipIdAndEntryDate(
                1L, previousWorkingDay
        )).thenReturn(Optional.of(entry));

        scheduledReminderService.runScheduledReminders();

        verify(reminderNotificationService, never())
                .createReminderIfAbsent(
                        anyLong(),
                        anyLong(),
                        eq("APPROVAL_OVERDUE"),
                        anyString(),
                        anyString(),
                        anyString(),
                        any()
                );
    }

    @Test
    void shouldContinueCheckingOtherInternshipsAfterFailure() {
        Internship secondInternship = mock(Internship.class);

        when(secondInternship.getId()).thenReturn(20L);
        when(secondInternship.getInternId()).thenReturn(21L);
        when(secondInternship.getSupervisorId()).thenReturn(22L);
        when(secondInternship.getStartDate())
                .thenReturn(previousWorkingDay.minusDays(10));
        when(secondInternship.getTitle())
                .thenReturn("Second Internship");

        when(internshipRepository.findActiveInternshipsForReminders(
                eq(InternshipStatus.ACTIVE),
                eq(today)
        )).thenReturn(List.of(internship, secondInternship));

        when(logbookEntryRepository.findByInternshipIdAndEntryDate(
                1L, previousWorkingDay
        )).thenThrow(new RuntimeException("Simulated failure"));

        when(logbookEntryRepository.findByInternshipIdAndEntryDate(
                20L, previousWorkingDay
        )).thenReturn(Optional.empty());

        scheduledReminderService.runScheduledReminders();

        verify(reminderNotificationService).createReminderIfAbsent(
                eq(20L),
                eq(21L),
                eq("MISSING_LOGBOOK"),
                eq(previousWorkingDay.toString()),
                eq("Missing logbook entry"),
                contains(previousWorkingDay.toString()),
                isNull()
        );
    }

    @Test
    void shouldUsePreviousFridayWhenTodayIsMonday() {
        if (today.getDayOfWeek() != DayOfWeek.MONDAY) {
            return;
        }

        LocalDate friday = today.minusDays(3);

        when(logbookEntryRepository.findByInternshipIdAndEntryDate(
                1L, friday
        )).thenReturn(Optional.empty());

        scheduledReminderService.runScheduledReminders();

        verify(logbookEntryRepository)
                .findByInternshipIdAndEntryDate(1L, friday);
    }
}
