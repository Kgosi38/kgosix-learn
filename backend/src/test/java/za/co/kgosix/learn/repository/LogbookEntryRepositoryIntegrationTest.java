
package za.co.kgosix.learn.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import za.co.kgosix.learn.entity.Internship;
import za.co.kgosix.learn.entity.LogbookEntry;
import za.co.kgosix.learn.entity.Organisation;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.LogbookStatus;
import za.co.kgosix.learn.enums.UserRole;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class LogbookEntryRepositoryIntegrationTest {

    @Autowired
    private OrganisationRepository organisationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private InternshipRepository internshipRepository;

    @Autowired
    private LogbookEntryRepository logbookEntryRepository;

    private Internship createTestInternship(String suffix) {

        Organisation organisation = new Organisation();
        organisation.setName("Logbook Test Organisation " + suffix);
        organisation.setContactEmail(
                "logbook-org-" + suffix + "@example.test"
        );

        organisation = organisationRepository.saveAndFlush(organisation);

        User intern = new User(
                organisation.getId(),
                "Logbook Test Intern",
                "logbook-intern-" + suffix + "@example.test",
                "test-password-hash",
                UserRole.INTERN
        );

        intern = userRepository.saveAndFlush(intern);

        User supervisor = new User(
                organisation.getId(),
                "Logbook Test Supervisor",
                "logbook-supervisor-" + suffix + "@example.test",
                "test-password-hash",
                UserRole.SUPERVISOR
        );

        supervisor = userRepository.saveAndFlush(supervisor);

        Internship internship = new Internship(
                organisation.getId(),
                intern.getId(),
                supervisor.getId(),
                "Software Development Internship",
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2027, 11, 1)
        );

        return internshipRepository.saveAndFlush(internship);
    }

    @Test
    void canSaveAndRetrieveLogbookEntry() {

        Internship internship = createTestInternship("save");

        LogbookEntry entry = new LogbookEntry(
                internship.getId(),
                LocalDate.of(2026, 11, 11),
                "Developed REST API endpoints",
                new BigDecimal("7.50")
        );

        LogbookEntry saved =
                logbookEntryRepository.saveAndFlush(entry);

        assertNotNull(saved.getId());

        LogbookEntry retrieved = logbookEntryRepository
                .findById(saved.getId())
                .orElseThrow();

        assertEquals(
                "Developed REST API endpoints",
                retrieved.getActivities()
        );

        assertEquals(
                0,
                new BigDecimal("7.50")
                        .compareTo(retrieved.getHoursWorked())
        );

        assertEquals(
                LogbookStatus.DRAFT,
                retrieved.getStatus()
        );

        assertNotNull(retrieved.getCreatedAt());
        assertNotNull(retrieved.getUpdatedAt());
    }

    @Test
    void canFindEntriesByInternship() {

        Internship internshipA = createTestInternship("filter-a");
        Internship internshipB = createTestInternship("filter-b");

        logbookEntryRepository.saveAndFlush(
                new LogbookEntry(
                        internshipA.getId(),
                        LocalDate.of(2026, 11, 10),
                        "Worked on Java backend",
                        new BigDecimal("6.00")
                )
        );

        logbookEntryRepository.saveAndFlush(
                new LogbookEntry(
                        internshipA.getId(),
                        LocalDate.of(2026, 11, 11),
                        "Created database tables",
                        new BigDecimal("8.00")
                )
        );

        logbookEntryRepository.saveAndFlush(
                new LogbookEntry(
                        internshipB.getId(),
                        LocalDate.of(2026, 11, 11),
                        "Worked on frontend",
                        new BigDecimal("5.00")
                )
        );

        List<LogbookEntry> entries =
                logbookEntryRepository
                        .findByInternshipIdOrderByEntryDateDesc(
                                internshipA.getId()
                        );

        assertEquals(2, entries.size());

        assertEquals(
                internshipA.getId(),
                entries.get(0).getInternshipId()
        );

        assertEquals(
                LocalDate.of(2026, 11, 11),
                entries.get(0).getEntryDate()
        );

        assertEquals(
                LocalDate.of(2026, 11, 10),
                entries.get(1).getEntryDate()
        );
    }

    @Test
    void cannotCreateDuplicateEntryForSameInternshipAndDate() {

        Internship internship = createTestInternship("duplicate");

        LocalDate date = LocalDate.of(2026, 11, 11);

        logbookEntryRepository.saveAndFlush(
                new LogbookEntry(
                        internship.getId(),
                        date,
                        "First entry",
                        new BigDecimal("4.00")
                )
        );

        assertTrue(
                logbookEntryRepository
                        .existsByInternshipIdAndEntryDate(
                                internship.getId(),
                                date
                        )
        );

        LogbookEntry duplicate = new LogbookEntry(
                internship.getId(),
                date,
                "Duplicate entry",
                new BigDecimal("3.00")
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> logbookEntryRepository.saveAndFlush(duplicate)
        );
    }
}
