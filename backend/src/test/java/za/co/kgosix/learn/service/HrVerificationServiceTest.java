package za.co.kgosix.learn.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import za.co.kgosix.learn.dto.HrReviewRequest;
import za.co.kgosix.learn.entity.Internship;
import za.co.kgosix.learn.entity.LogbookEntry;
import za.co.kgosix.learn.entity.LogbookHrReview;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.HrReviewDecision;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.repository.InternshipRepository;
import za.co.kgosix.learn.repository.LogbookEntryRepository;
import za.co.kgosix.learn.repository.LogbookHrReviewRepository;
import za.co.kgosix.learn.repository.LogbookAuditEventRepository;
import za.co.kgosix.learn.repository.UserRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class HrVerificationServiceTest {

    private UserRepository users;
    private InternshipRepository internships;
    private LogbookEntryRepository entries;
    private LogbookHrReviewRepository reviews;
    private LogbookAuditEventRepository auditEvents;
    private NotificationService notifications;
    private HrVerificationService service;
    private User hrReviewer;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        internships = mock(InternshipRepository.class);
        entries = mock(LogbookEntryRepository.class);
        reviews = mock(LogbookHrReviewRepository.class);
        auditEvents = mock(LogbookAuditEventRepository.class);
        notifications = mock(NotificationService.class);
        service = new HrVerificationService(
                users, internships, entries, reviews, auditEvents, notifications
        );

        hrReviewer = mock(User.class);
        when(hrReviewer.getId()).thenReturn(4L);
        when(hrReviewer.getRole()).thenReturn(UserRole.HR);
        when(hrReviewer.getOrganisationId()).thenReturn(1L);
        when(users.findByEmailIgnoreCase("hr@example.com"))
                .thenReturn(Optional.of(hrReviewer));

        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        "hr@example.com",
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_HR"))
                )
        );
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldRecordIndependentHrVerification() {
        LogbookEntry entry = approvedEntry();
        Internship internship = internship(1L, 2L, 3L);

        when(entries.findByIdForUpdate(10L)).thenReturn(Optional.of(entry));
        when(internships.findById(20L)).thenReturn(Optional.of(internship));
        when(reviews.findFirstByLogbookEntryIdOrderByCreatedAtDescIdDesc(10L))
                .thenReturn(Optional.empty());
        when(reviews.save(any(LogbookHrReview.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.review(
                10L,
                new HrReviewRequest(HrReviewDecision.VERIFIED, "Checked against records")
        );

        assertEquals(HrReviewDecision.VERIFIED, response.decision());
        assertEquals(4L, response.reviewerUserId());
        verify(reviews).save(any(LogbookHrReview.class));
    }

    @Test
    void shouldRequireAReasonWhenHrRejectsVerification() {
        LogbookEntry entry = approvedEntry();
        when(entries.findByIdForUpdate(10L)).thenReturn(Optional.of(entry));
        when(internships.findById(20L)).thenReturn(
                Optional.of(internship(1L, 2L, 3L))
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.review(
                        10L,
                        new HrReviewRequest(HrReviewDecision.REJECTED, " ")
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(reviews, never()).save(any(LogbookHrReview.class));
    }

    @Test
    void shouldReturnEntryToInternWhenHrRejectsVerification() {
        LogbookEntry entry = approvedEntry();
        when(entries.findByIdForUpdate(10L)).thenReturn(Optional.of(entry));
        when(internships.findById(20L)).thenReturn(
                Optional.of(internship(1L, 2L, 3L))
        );
        when(reviews.findFirstByLogbookEntryIdOrderByCreatedAtDescIdDesc(10L))
                .thenReturn(Optional.empty());
        when(reviews.save(any(LogbookHrReview.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(entries.saveAndFlush(entry)).thenReturn(entry);

        var response = service.review(
                10L,
                new HrReviewRequest(HrReviewDecision.REJECTED, "Please attach supporting evidence")
        );

        assertEquals(HrReviewDecision.REJECTED, response.decision());
        assertEquals(za.co.kgosix.learn.enums.LogbookStatus.HR_REJECTED, entry.getStatus());
        verify(auditEvents).save(any(za.co.kgosix.learn.entity.LogbookAuditEvent.class));
        verify(notifications).createNotification(
                eq(2L), eq("HR_LOGBOOK_REJECTED"), anyString(), anyString(), eq(10L)
        );
    }

    @Test
    void shouldPreventSupervisorFromReviewingTheirOwnInternshipAsHr() {
        when(hrReviewer.getId()).thenReturn(3L);
        when(entries.findByIdForUpdate(10L)).thenReturn(
                Optional.of(approvedEntry())
        );
        when(internships.findById(20L)).thenReturn(
                Optional.of(internship(1L, 2L, 3L))
        );

        assertThrows(
                org.springframework.security.access.AccessDeniedException.class,
                () -> service.review(
                        10L,
                        new HrReviewRequest(HrReviewDecision.VERIFIED, null)
                )
        );

        verify(reviews, never()).save(any(LogbookHrReview.class));
    }

    private LogbookEntry approvedEntry() {
        LogbookEntry entry = new LogbookEntry(
                20L,
                LocalDate.now(),
                "Completed assigned work",
                BigDecimal.valueOf(7.5)
        );
        entry.submit();
        entry.approve();
        return entry;
    }

    private Internship internship(Long organisationId, Long internId, Long supervisorId) {
        return new Internship(
                organisationId,
                internId,
                supervisorId,
                "Software Development",
                LocalDate.now().minusMonths(1),
                null
        );
    }
}
