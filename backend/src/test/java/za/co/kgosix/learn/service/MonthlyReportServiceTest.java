package za.co.kgosix.learn.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import za.co.kgosix.learn.entity.Internship;
import za.co.kgosix.learn.entity.LogbookEntry;
import za.co.kgosix.learn.entity.Organisation;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.LogbookStatus;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.repository.InternshipRepository;
import za.co.kgosix.learn.repository.LogbookEntryRepository;
import za.co.kgosix.learn.repository.OrganisationRepository;
import za.co.kgosix.learn.repository.UserRepository;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MonthlyReportServiceTest {

    private InternshipRepository internshipRepository;
    private LogbookEntryRepository logbookEntryRepository;
    private OrganisationRepository organisationRepository;
    private UserRepository userRepository;

    private MonthlyReportService service;

    private User actor;
    private User intern;
    private User supervisor;
    private Internship internship;
    private Organisation organisation;

    private List<LogbookEntry> entries;

    @BeforeEach
    void setUp() {
        internshipRepository = mock(InternshipRepository.class);
        logbookEntryRepository = mock(LogbookEntryRepository.class);
        organisationRepository = mock(OrganisationRepository.class);
        userRepository = mock(UserRepository.class);

        service = new MonthlyReportService(
                internshipRepository,
                logbookEntryRepository,
                organisationRepository,
                userRepository
        );

        actor = mock(User.class);
        intern = mock(User.class);
        supervisor = mock(User.class);
        internship = mock(Internship.class);
        organisation = mock(Organisation.class);

        when(actor.getEmail()).thenReturn("intern@example.com");
        when(actor.isEnabled()).thenReturn(true);
        when(actor.getRole()).thenReturn(UserRole.INTERN);
        when(actor.getId()).thenReturn(30L);
        when(actor.getOrganisationId()).thenReturn(20L);

        when(intern.getFullName()).thenReturn("Test Intern");
        when(supervisor.getFullName()).thenReturn("Test Supervisor");

        when(internship.getOrganisationId()).thenReturn(20L);
        when(internship.getInternId()).thenReturn(30L);
        when(internship.getSupervisorId()).thenReturn(40L);
        when(internship.getTitle()).thenReturn("Software Development Internship");
        when(internship.getStartDate()).thenReturn(LocalDate.of(2026, 1, 1));
        when(internship.getEndDate()).thenReturn(LocalDate.of(2026, 12, 31));

        when(organisation.getName()).thenReturn("Test Organisation");

        when(userRepository.findByEmailIgnoreCase("intern@example.com"))
                .thenReturn(Optional.of(actor));
        when(internshipRepository.findById(10L))
                .thenReturn(Optional.of(internship));
        when(userRepository.findById(30L))
                .thenReturn(Optional.of(intern));
        when(userRepository.findById(40L))
                .thenReturn(Optional.of(supervisor));
        when(organisationRepository.findById(20L))
                .thenReturn(Optional.of(organisation));

        entries = List.of(
                createEntry(
                        LocalDate.of(2026, 12, 2),
                        "Build API endpoint",
                        "5.00",
                        LogbookStatus.APPROVED
                ),
                createEntry(
                        LocalDate.of(2026, 12, 5),
                        "Write unit tests",
                        "2.00",
                        LogbookStatus.SUBMITTED
                ),
                createEntry(
                        LocalDate.of(2026, 12, 8),
                        "Review database design",
                        "1.00",
                        LogbookStatus.DRAFT
                ),
                createEntry(
                        LocalDate.of(2026, 12, 10),
                        "Fix authentication bug",
                        "3.00",
                        LogbookStatus.REJECTED
                )
        );

        when(logbookEntryRepository
                .findByInternshipIdAndEntryDateGreaterThanEqualAndEntryDateLessThanOrderByEntryDateAsc(
                        10L,
                        LocalDate.of(2026, 12, 1),
                        LocalDate.of(2027, 1, 1)
                ))
                .thenReturn(entries);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "intern@example.com",
                        "password",
                        List.of()
                )
        );
    }

    @AfterEach
    void cleanUp() {
        SecurityContextHolder.clearContext();
    }

    private LogbookEntry createEntry(
            LocalDate date,
            String activities,
            String hours,
            LogbookStatus status
    ) {
        LogbookEntry entry = mock(LogbookEntry.class);

        when(entry.getEntryDate()).thenReturn(date);
        when(entry.getActivities()).thenReturn(activities);
        when(entry.getHoursWorked()).thenReturn(new BigDecimal(hours));
        when(entry.getStatus()).thenReturn(status);
        when(entry.getSupervisorFeedback()).thenReturn(null);
        when(entry.getReviewedAt()).thenReturn(null);

        return entry;
    }

    @Test
    void shouldGenerateReadablePdfReport() throws Exception {
        byte[] report = service.generateMonthlyReport(
                10L, 2026, 12, MonthlyReportFormat.PDF
        );

        assertNotNull(report);
        assertTrue(report.length > 0);

        try (PDDocument document = Loader.loadPDF(report)) {
            assertFalse(document.isEncrypted());
            assertTrue(document.getNumberOfPages() >= 1);

            String content = new PDFTextStripper().getText(document);

            assertTrue(content.contains("WORKTRAIL"));
            assertTrue(content.contains("Test Organisation"));
            assertTrue(content.contains("Test Intern"));
            assertTrue(content.contains("Test Supervisor"));
            assertTrue(content.contains("Software Development Internship"));
            assertTrue(content.contains("Build API endpoint"));
            assertTrue(content.contains("Approved hours"));
            assertTrue(content.contains("5.00"));
            assertTrue(content.contains("Pending hours"));
            assertTrue(content.contains("2.00"));
            assertTrue(content.contains("Draft hours"));
            assertTrue(content.contains("1.00"));
            assertTrue(content.contains("Rejected hours"));
            assertTrue(content.contains("3.00"));
        }
    }

    @Test
    void shouldGenerateReadableWordReport() throws Exception {
        byte[] report = service.generateMonthlyReport(
                10L, 2026, 12, MonthlyReportFormat.DOCX
        );

        assertNotNull(report);
        assertTrue(report.length > 0);

        try (XWPFDocument document = new XWPFDocument(
                new ByteArrayInputStream(report)
        )) {
            String paragraphs = document.getParagraphs()
                    .stream()
                    .map(paragraph -> paragraph.getText())
                    .reduce("", (first, second) -> first + " " + second);

            String tables = document.getTables()
                    .stream()
                    .flatMap(table -> table.getRows().stream())
                    .flatMap(row -> row.getTableCells().stream())
                    .map(cell -> cell.getText())
                    .reduce("", (first, second) -> first + " " + second);

            String content = paragraphs + " " + tables;

            assertTrue(content.contains("WORKTRAIL"));
            assertTrue(content.contains("Test Organisation"));
            assertTrue(content.contains("Test Intern"));
            assertTrue(content.contains("Test Supervisor"));
            assertTrue(content.contains("Software Development Internship"));
            assertTrue(content.contains("Build API endpoint"));
            assertTrue(content.contains("Approved hours"));
            assertTrue(content.contains("5.00"));
            assertTrue(content.contains("Pending hours"));
            assertTrue(content.contains("2.00"));
        }
    }

    @Test
    void shouldGenerateReadableExcelReport() throws Exception {
        byte[] report = service.generateMonthlyReport(
                10L, 2026, 12, MonthlyReportFormat.XLSX
        );

        assertNotNull(report);
        assertTrue(report.length > 0);

        try (XSSFWorkbook workbook = new XSSFWorkbook(
                new ByteArrayInputStream(report)
        )) {
            assertEquals(2, workbook.getNumberOfSheets());
            assertEquals("Monthly Summary", workbook.getSheetName(0));
            assertEquals("Daily Entries", workbook.getSheetName(1));

            StringBuilder content = new StringBuilder();

            workbook.forEach(sheet ->
                    sheet.forEach(row ->
                            row.forEach(cell ->
                                    content.append(cell.toString()).append(" ")
                            )
                    )
            );

            String text = content.toString();

            assertTrue(text.contains("Test Organisation"));
            assertTrue(text.contains("Test Intern"));
            assertTrue(text.contains("Test Supervisor"));
            assertTrue(text.contains("Software Development Internship"));
            assertTrue(text.contains("Approved hours"));
            assertTrue(text.contains("Pending hours"));
            assertTrue(text.contains("Build API endpoint"));
            assertTrue(text.contains("Write unit tests"));
        }
    }

    @Test
    void shouldGenerateCsvReportWithCorrectContentAndUtf8Bom() {
        byte[] report = service.generateMonthlyReport(
                10L, 2026, 12, MonthlyReportFormat.CSV
        );

        assertNotNull(report);
        assertTrue(report.length > 0);

        String content = new String(report, StandardCharsets.UTF_8);

        assertTrue(content.startsWith("\uFEFF"));
        assertTrue(content.contains("WORKTRAIL MONTHLY INTERNSHIP REPORT"));
        assertTrue(content.contains("Test Organisation"));
        assertTrue(content.contains("Test Intern"));
        assertTrue(content.contains("Test Supervisor"));
        assertTrue(content.contains("Software Development Internship"));
        assertTrue(content.contains("Approved hours,5.00"));
        assertTrue(content.contains("Pending hours,2.00"));
        assertTrue(content.contains("Draft hours,1.00"));
        assertTrue(content.contains("Rejected hours,3.00"));
        assertTrue(content.contains("Build API endpoint"));
        assertTrue(content.contains("Write unit tests"));
        assertTrue(content.contains("Review database design"));
        assertTrue(content.contains("Fix authentication bug"));
    }

    @Test
    void shouldRejectInvalidReportMonth() {
        assertThrows(
                ResponseStatusException.class,
                () -> service.generateMonthlyReport(
                        10L, 2026, 13, MonthlyReportFormat.PDF
                )
        );
    }

    @Test
    void shouldRejectInvalidInternshipId() {
        assertThrows(
                ResponseStatusException.class,
                () -> service.generateMonthlyReport(
                        0L, 2026, 12, MonthlyReportFormat.PDF
                )
        );
    }

    @Test
    void shouldRejectInternAccessToAnotherInternship() {
        when(internship.getInternId()).thenReturn(999L);

        assertThrows(
                AccessDeniedException.class,
                () -> service.generateMonthlyReport(
                        10L, 2026, 12, MonthlyReportFormat.PDF
                )
        );
    }

    @Test
    void shouldSupportWordAndExcelFormatAliases() {
        assertEquals(
                MonthlyReportFormat.DOCX,
                MonthlyReportFormat.from("word")
        );

        assertEquals(
                MonthlyReportFormat.XLSX,
                MonthlyReportFormat.from("excel")
        );
    }

    @Test
    void shouldDefaultToPdfWhenFormatIsBlankOrNull() {
        assertEquals(
                MonthlyReportFormat.PDF,
                MonthlyReportFormat.from(null)
        );

        assertEquals(
                MonthlyReportFormat.PDF,
                MonthlyReportFormat.from(" ")
        );
    }
}
