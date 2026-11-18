

package za.co.kgosix.learn.controller;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MvcResult;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import za.co.kgosix.learn.entity.Internship;
import za.co.kgosix.learn.entity.LogbookEntry;
import za.co.kgosix.learn.entity.Organisation;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.LogbookStatus;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.repository.InternshipRepository;
import za.co.kgosix.learn.repository.LogbookAuditEventRepository;
import za.co.kgosix.learn.repository.LogbookEntryRepository;
import za.co.kgosix.learn.repository.OrganisationRepository;
import za.co.kgosix.learn.repository.UserRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class InternshipProgressDashboardIntegrationTest {

    private static final String PASSWORD = "TestPassword123!";

    private static final String DASHBOARD_URL =
            "/api/internships/progress-dashboard";

    @Autowired
    private MockMvc mockMvc;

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

    private final List<Long> organisationIds = new ArrayList<>();

    private MockHttpSession loginAndGetSession(User user) throws Exception {
        String loginBody = """
                {
                  "email": "%s",
                  "password": "%s"
                }
                """.formatted(user.getEmail(), PASSWORD);

        MvcResult result = mockMvc.perform(
                        post("/api/auth/login")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(loginBody)
                )
                .andExpect(status().isOk())
                .andReturn();

        HttpSession session = result.getRequest().getSession(false);
        assertNotNull(session, "Successful login must create an authenticated session");
        assertInstanceOf(MockHttpSession.class, session);
        return (MockHttpSession) session;
    }

    private TransactionTemplate transactionTemplate() {
        return new TransactionTemplate(transactionManager);
    }

    private record Fixture(
            Organisation organisation,
            User intern,
            User supervisor,
            User admin,
            Internship internship
    ) {
    }

    // =========================================================
    // CREATE TEST DATA
    // =========================================================

    private Fixture createFixture(BigDecimal requiredHours) {

        Fixture fixture = transactionTemplate().execute(status -> {

            String suffix = UUID.randomUUID().toString().substring(0, 8);

            Organisation organisation = new Organisation();

            organisation.setName(
                    "Dashboard API Test " + suffix
            );

            organisation.setContactEmail(
                    "dashboard-org-" + suffix + "@example.test"
            );

            organisation = organisationRepository.saveAndFlush(
                    organisation
            );

            organisationIds.add(organisation.getId());

            User intern = createUser(
                    organisation.getId(),
                    "Dashboard Test Intern",
                    "dashboard-intern-" + suffix + "@example.test",
                    UserRole.INTERN
            );

            User supervisor = createUser(
                    organisation.getId(),
                    "Dashboard Test Supervisor",
                    "dashboard-supervisor-" + suffix + "@example.test",
                    UserRole.SUPERVISOR
            );

            User admin = createUser(
                    organisation.getId(),
                    "Dashboard Test Admin",
                    "dashboard-admin-" + suffix + "@example.test",
                    UserRole.ADMIN
            );

            Internship internship = internshipRepository.saveAndFlush(
                    new Internship(
                            organisation.getId(),
                            intern.getId(),
                            supervisor.getId(),
                            "Dashboard Test Internship",
                            LocalDate.now().minusDays(60),
                            null,
                            requiredHours
                    )
            );

            return new Fixture(
                    organisation,
                    intern,
                    supervisor,
                    admin,
                    internship
            );
        });

        assertNotNull(fixture);
        return fixture;
    }

    private User createUser(
            Long organisationId,
            String fullName,
            String email,
            UserRole role
    ) {
        return userRepository.saveAndFlush(
                new User(
                        organisationId,
                        fullName,
                        email,
                        passwordEncoder.encode(PASSWORD),
                        role
                )
        );
    }

    private void addEntry(
            Fixture fixture,
            int daysAgo,
            String hours,
            LogbookStatus logbookStatus
    ) {
        transactionTemplate().executeWithoutResult(status -> {

            LogbookEntry entry = new LogbookEntry(
                    fixture.internship().getId(),
                    LocalDate.now().minusDays(daysAgo),
                    "Dashboard integration test activity",
                    new BigDecimal(hours)
            );

            ReflectionTestUtils.setField(
                    entry,
                    "status",
                    logbookStatus
            );

            logbookEntryRepository.saveAndFlush(entry);
        });
    }

    // =========================================================
    // DASHBOARD DATA TESTS
    // =========================================================

    @Test
    void organisationAdminCanViewDashboard() throws Exception {

        Fixture fixture = createFixture(
                new BigDecimal("480.00")
        );

        mockMvc.perform(
                        get(DASHBOARD_URL)
                                .session(loginAndGetSession(fixture.admin()))
                )
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].internshipId").value(
                        fixture.internship().getId()
                ))
                .andExpect(jsonPath("$[0].organisationId").value(
                        fixture.organisation().getId()
                ))
                .andExpect(jsonPath("$[0].internId").value(
                        fixture.intern().getId()
                ))
                .andExpect(jsonPath("$[0].internName").value(
                        fixture.intern().getFullName()
                ))
                .andExpect(jsonPath("$[0].supervisorName").value(
                        fixture.supervisor().getFullName()
                ))
                .andExpect(jsonPath("$[0].internshipTitle").value(
                        "Dashboard Test Internship"
                ))
                .andExpect(jsonPath("$[0].requiredHours").value(480.0))
                .andExpect(jsonPath("$[0].approvedHours").value(0))
                .andExpect(jsonPath("$[0].completionPercentage").value(0))
                .andExpect(jsonPath("$[0].progressStatus").value(
                        "NOT_STARTED"
                ));
    }

    @Test
    void dashboardCalculatesApprovedAndPendingHours() throws Exception {

        Fixture fixture = createFixture(
                new BigDecimal("100.00")
        );

        addEntry(fixture, 3, "10.00", LogbookStatus.APPROVED);
        addEntry(fixture, 2, "15.00", LogbookStatus.APPROVED);
        addEntry(fixture, 1, "5.00", LogbookStatus.SUBMITTED);

        mockMvc.perform(
                        get(DASHBOARD_URL)
                                .session(loginAndGetSession(fixture.admin()))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].approvedHours").value(25.0))
                .andExpect(jsonPath("$[0].pendingHours").value(5.0))
                .andExpect(jsonPath("$[0].requiredHours").value(100.0))
                .andExpect(jsonPath("$[0].remainingHours").value(75.0))
                .andExpect(jsonPath("$[0].completionPercentage").value(25.0))
                .andExpect(jsonPath("$[0].progressStatus").value(
                        "IN_PROGRESS"
                ));
    }

    @Test
    void dashboardShowsCompletedInternship() throws Exception {

        Fixture fixture = createFixture(
                new BigDecimal("16.00")
        );

        addEntry(fixture, 2, "8.00", LogbookStatus.APPROVED);
        addEntry(fixture, 1, "8.00", LogbookStatus.APPROVED);

        mockMvc.perform(
                        get(DASHBOARD_URL)
                                .session(loginAndGetSession(fixture.admin()))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].approvedHours").value(16.0))
                .andExpect(jsonPath("$[0].remainingHours").value(0))
                .andExpect(jsonPath("$[0].completionPercentage").value(100.0))
                .andExpect(jsonPath("$[0].progressStatus").value(
                        "COMPLETED"
                ));
    }

    @Test
    void dashboardHandlesMissingRequiredHours() throws Exception {

        Fixture fixture = createFixture(null);

        addEntry(fixture, 1, "8.00", LogbookStatus.APPROVED);

        mockMvc.perform(
                        get(DASHBOARD_URL)
                                .session(loginAndGetSession(fixture.admin()))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].approvedHours").value(8.0))
                .andExpect(jsonPath("$[0].requiredHours").value(
                        nullValue()
                ))
                .andExpect(jsonPath("$[0].remainingHours").value(
                        nullValue()
                ))
                .andExpect(jsonPath("$[0].completionPercentage").value(
                        nullValue()
                ))
                .andExpect(jsonPath("$[0].progressStatus").value(
                        "NOT_CONFIGURED"
                ));
    }

    @Test
    void dashboardOnlyReturnsOwnOrganisationInternships()
            throws Exception {

        Fixture owner = createFixture(
                new BigDecimal("480.00")
        );

        Fixture otherOrganisation = createFixture(
                new BigDecimal("240.00")
        );

        mockMvc.perform(
                        get(DASHBOARD_URL)
                                .session(loginAndGetSession(owner.admin()))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].internshipId").value(
                        owner.internship().getId()
                ))
                .andExpect(jsonPath("$[0].organisationId").value(
                        owner.organisation().getId()
                ));

        // The other organisation's internship must not
        // appear in the response.
        mockMvc.perform(
                        get(DASHBOARD_URL)
                                .session(loginAndGetSession(otherOrganisation.admin()))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].internshipId").value(
                        otherOrganisation.internship().getId()
                ));
    }

    @Test
    void organisationWithoutInternshipsGetsEmptyDashboard()
            throws Exception {

        Fixture fixture = createFixture(
                new BigDecimal("480.00")
        );

        // Remove the internship but keep the organisation
        // and its administrator.
        transactionTemplate().executeWithoutResult(status -> {
            internshipRepository.delete(
                    fixture.internship()
            );
            internshipRepository.flush();
        });

        mockMvc.perform(
                        get(DASHBOARD_URL)
                                .session(loginAndGetSession(fixture.admin()))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    // =========================================================
    // ACCESS CONTROL TESTS
    // =========================================================

    @Test
    void internCannotViewDashboard() throws Exception {

        Fixture fixture = createFixture(
                new BigDecimal("480.00")
        );

        mockMvc.perform(
                        get(DASHBOARD_URL)
                                .session(loginAndGetSession(fixture.intern()))
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void supervisorCannotViewDashboard() throws Exception {

        Fixture fixture = createFixture(
                new BigDecimal("480.00")
        );

        mockMvc.perform(
                        get(DASHBOARD_URL)
                                .session(loginAndGetSession(fixture.supervisor()))
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedUserCannotViewDashboard()
            throws Exception {

        mockMvc.perform(
                        get(DASHBOARD_URL)
                )
                .andExpect(status().isUnauthorized());
    }

    // =========================================================
    // CLEANUP
    // =========================================================

    @AfterEach
    void cleanup() {

        if (organisationIds.isEmpty()) {
            return;
        }

        transactionTemplate().executeWithoutResult(status -> {

            for (Long organisationId : organisationIds) {

                List<Internship> internships =
                        internshipRepository.findAll()
                                .stream()
                                .filter(internship ->
                                        organisationId.equals(
                                                internship.getOrganisationId()
                                        ))
                                .toList();

                for (Internship internship : internships) {

                    List<LogbookEntry> entries =
                            logbookEntryRepository
                                    .findByInternshipIdOrderByEntryDateDesc(
                                            internship.getId()
                                    );

                    for (LogbookEntry entry : entries) {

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
                }

                internshipRepository.flush();

                userRepository.findAll()
                        .stream()
                        .filter(user ->
                                organisationId.equals(
                                        user.getOrganisationId()
                                ))
                        .forEach(userRepository::delete);

                userRepository.flush();

                organisationRepository.deleteById(organisationId);
            }

            organisationRepository.flush();
        });

        organisationIds.clear();
    }
}
