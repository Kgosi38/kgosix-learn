
package za.co.kgosix.learn.controller;

import jakarta.servlet.http.HttpSession;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;

import za.co.kgosix.learn.entity.Internship;
import za.co.kgosix.learn.entity.LogbookEntry;
import za.co.kgosix.learn.entity.Organisation;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.LogbookAuditAction;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.repository.InternshipRepository;
import za.co.kgosix.learn.repository.LogbookAuditEventRepository;
import za.co.kgosix.learn.repository.LogbookEntryRepository;
import za.co.kgosix.learn.repository.OrganisationRepository;
import za.co.kgosix.learn.repository.UserRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class LogbookCommittedVersionIntegrationTest {

    private static final String PASSWORD = "TestPassword123!";

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private OrganisationRepository organisationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private InternshipRepository internshipRepository;

    @Autowired
    private LogbookEntryRepository logbookEntryRepository;

    @Autowired
    private LogbookAuditEventRepository auditRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private Long testOrganisationId;

    private TransactionTemplate transactionTemplate() {
        return new TransactionTemplate(transactionManager);
    }

    private MockMvc mockMvc() {
        return MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    private record Fixture(
            String internEmail,
            Long entryId,
            Long originalVersion
    ) {
    }

    // =========================================================
    // CREATE TEST FIXTURE
    // =========================================================

    private Fixture createFixture() {

        return transactionTemplate().execute(status -> {

            String suffix = UUID.randomUUID()
                    .toString()
                    .substring(0, 8);

            Organisation organisation = new Organisation();

            organisation.setName(
                    "Committed Version Test " + suffix
            );

            organisation.setContactEmail(
                    "version-org-" + suffix + "@example.test"
            );

            organisation = organisationRepository.saveAndFlush(
                    organisation
            );

            testOrganisationId = organisation.getId();

            User intern = userRepository.saveAndFlush(
                    new User(
                            organisation.getId(),
                            "Version Test Intern",
                            "version-intern-" + suffix + "@example.test",
                            passwordEncoder.encode(PASSWORD),
                            UserRole.INTERN
                    )
            );

            User supervisor = userRepository.saveAndFlush(
                    new User(
                            organisation.getId(),
                            "Version Test Supervisor",
                            "version-supervisor-" + suffix + "@example.test",
                            passwordEncoder.encode(PASSWORD),
                            UserRole.SUPERVISOR
                    )
            );

            Internship internship = internshipRepository.saveAndFlush(
                    new Internship(
                            organisation.getId(),
                            intern.getId(),
                            supervisor.getId(),
                            "Backend Development Internship",
                            LocalDate.now().minusDays(30),
                            null
                    )
            );

            LogbookEntry entry = logbookEntryRepository.saveAndFlush(
                    new LogbookEntry(
                            internship.getId(),
                            LocalDate.now().minusDays(1),
                            "Original committed activities",
                            new BigDecimal("6.00")
                    )
            );

            return new Fixture(
                    intern.getEmail(),
                    entry.getId(),
                    entry.getVersion()
            );
        });
    }

    // =========================================================
    // SESSION AUTHENTICATION
    // =========================================================

    private MockHttpSession loginAndGetSession(
            MockMvc mvc,
            String email,
            String password
    ) throws Exception {

        String loginBody = """
                {
                  "email": "%s",
                  "password": "%s"
                }
                """.formatted(email, password);

        MvcResult result = mvc.perform(
                        post("/api/auth/login")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(loginBody)
                )
                .andExpect(status().isOk())
                .andReturn();

        HttpSession session = result
                .getRequest()
                .getSession(false);

        assertNotNull(
                session,
                "Successful login must create an authenticated session"
        );

        assertInstanceOf(MockHttpSession.class, session);

        return (MockHttpSession) session;
    }

    // =========================================================
    // BUILD UPDATE REQUEST BODY
    // =========================================================

    private String updateBody(
            String activities,
            String hoursWorked,
            Long version
    ) {

        return """
                {
                  "activities": "%s",
                  "hoursWorked": %s,
                  "version": %d
                }
                """.formatted(
                activities,
                hoursWorked,
                version
        );
    }

    // =========================================================
    // TEST COMMITTED OPTIMISTIC LOCKING
    // =========================================================

    @Test
    void staleHttpUpdateCannotOverwriteCommittedChanges()
            throws Exception {

        Fixture fixture = createFixture();

        assertNotNull(fixture);
        assertNotNull(fixture.originalVersion());

        String url = "/api/logbook-entries/" + fixture.entryId();

        long originalVersion = fixture.originalVersion();

        MockMvc mvc = mockMvc();

        // Log in once and reuse the authenticated session.
        MockHttpSession internSession = loginAndGetSession(
                mvc,
                fixture.internEmail(),
                PASSWORD
        );

        // First HTTP request updates the entry.

        mvc.perform(
                        put(url)
                                .session(internSession)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(updateBody(
                                        "Latest committed activities",
                                        "7.50",
                                        originalVersion
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version")
                        .value(originalVersion + 1));

        // Verify the committed update and its audit event.

        transactionTemplate().executeWithoutResult(status -> {

            LogbookEntry saved = logbookEntryRepository
                    .findById(fixture.entryId())
                    .orElseThrow();

            assertEquals(
                    "Latest committed activities",
                    saved.getActivities()
            );

            assertEquals(
                    originalVersion + 1,
                    saved.getVersion()
            );

            var events = auditRepository
                    .findByLogbookEntryIdOrderByCreatedAtAscIdAsc(
                            fixture.entryId()
                    );

            assertEquals(1, events.size());

            assertEquals(
                    LogbookAuditAction.UPDATED,
                    events.get(0).getAction()
            );

            assertEquals(
                    saved.getVersion(),
                    events.get(0).getEntryVersion()
            );
        });

        // Simulate an outdated client sending the old version.

        mvc.perform(
                        put(url)
                                .session(internSession)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(updateBody(
                                        "Outdated activities",
                                        "4.00",
                                        originalVersion
                                ))
                )
                .andExpect(status().isConflict());

        // Confirm that the stale update changed nothing.

        transactionTemplate().executeWithoutResult(status -> {

            LogbookEntry saved = logbookEntryRepository
                    .findById(fixture.entryId())
                    .orElseThrow();

            assertEquals(
                    "Latest committed activities",
                    saved.getActivities()
            );

            assertEquals(
                    0,
                    new BigDecimal("7.50")
                            .compareTo(saved.getHoursWorked())
            );

            assertEquals(
                    originalVersion + 1,
                    saved.getVersion()
            );

            // A rejected stale request must not add an audit event.

            var events = auditRepository
                    .findByLogbookEntryIdOrderByCreatedAtAscIdAsc(
                            fixture.entryId()
                    );

            assertEquals(1, events.size());

            assertEquals(
                    LogbookAuditAction.UPDATED,
                    events.get(0).getAction()
            );
        });
    }

    // =========================================================
    // CLEAN UP TEST DATA
    // =========================================================

    @AfterEach
    void cleanupTestData() {

        if (testOrganisationId == null) {
            return;
        }

        transactionTemplate().executeWithoutResult(status -> {

            internshipRepository.findAll().stream()
                    .filter(internship ->
                            testOrganisationId.equals(
                                    internship.getOrganisationId()
                            ))
                    .forEach(internship -> {

                        var entries = logbookEntryRepository
                                .findByInternshipIdOrderByEntryDateDesc(
                                        internship.getId()
                                );

                        for (LogbookEntry entry : entries) {

                            // Delete audit events before their parent entry.

                            auditRepository
                                    .findByLogbookEntryIdOrderByCreatedAtAscIdAsc(
                                            entry.getId()
                                    )
                                    .forEach(auditRepository::delete);

                            auditRepository.flush();

                            logbookEntryRepository.delete(entry);
                        }

                        logbookEntryRepository.flush();

                        internshipRepository.delete(internship);
                    });

            internshipRepository.flush();

            // Delete users after their audit records.

            userRepository.findAll().stream()
                    .filter(user ->
                            testOrganisationId.equals(
                                    user.getOrganisationId()
                            ))
                    .forEach(userRepository::delete);

            userRepository.flush();

            // Delete the organisation last.

            organisationRepository.deleteById(testOrganisationId);

            organisationRepository.flush();
        });

        testOrganisationId = null;
    }
}
