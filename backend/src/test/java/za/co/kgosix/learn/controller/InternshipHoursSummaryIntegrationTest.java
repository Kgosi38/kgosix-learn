
package za.co.kgosix.learn.controller;

import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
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

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class InternshipHoursSummaryIntegrationTest {

    private static final String PASSWORD = "TestPassword123!";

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
            organisation.setName("Hours API Test " + suffix);
            organisation.setContactEmail(
                    "hours-org-" + suffix + "@example.test"
            );

            organisation = organisationRepository.saveAndFlush(
                    organisation
            );

            organisationIds.add(organisation.getId());

            User intern = createUser(
                    organisation.getId(),
                    "Hours Test Intern",
                    "intern-" + suffix + "@example.test",
                    UserRole.INTERN
            );

            User supervisor = createUser(
                    organisation.getId(),
                    "Hours Test Supervisor",
                    "supervisor-" + suffix + "@example.test",
                    UserRole.SUPERVISOR
            );

            User admin = createUser(
                    organisation.getId(),
                    "Hours Test Admin",
                    "admin-" + suffix + "@example.test",
                    UserRole.ADMIN
            );

            Internship internship = internshipRepository.saveAndFlush(
                    new Internship(
                            organisation.getId(),
                            intern.getId(),
                            supervisor.getId(),
                            "Hours Test Internship",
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
                    "Hours summary integration test activity",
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

    private String hoursUrl(Long internshipId) {
        return "/api/internships/"
                + internshipId
                + "/hours-summary";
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

        HttpSession session = result.getRequest().getSession(false);

        assertNotNull(
                session,
                "Successful login must create a session"
        );

        assertInstanceOf(MockHttpSession.class, session);

        return (MockHttpSession) session;
    }

    // =========================================================
    // HOURS CALCULATIONS AND PROGRESS STATUS
    // =========================================================

    @Test
    void calculatesHoursForEveryStatus() throws Exception {

        Fixture fixture = createFixture(
                new BigDecimal("100.00")
        );

        addEntry(fixture, 4, "6.50", LogbookStatus.APPROVED);
        addEntry(fixture, 3, "7.50", LogbookStatus.APPROVED);
        addEntry(fixture, 2, "4.00", LogbookStatus.SUBMITTED);
        addEntry(fixture, 1, "3.00", LogbookStatus.DRAFT);
        addEntry(fixture, 5, "2.00", LogbookStatus.REJECTED);

        mockMvc.perform(
                        get(hoursUrl(fixture.internship().getId()))
                                .session(loginAndGetSession(
                                        mockMvc,
                                        fixture.intern().getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.approvedHours").value(14.0))
                .andExpect(jsonPath("$.pendingHours").value(4.0))
                .andExpect(jsonPath("$.draftHours").value(3.0))
                .andExpect(jsonPath("$.rejectedHours").value(2.0))
                .andExpect(jsonPath("$.requiredHours").value(100.0))
                .andExpect(jsonPath("$.remainingHours").value(86.0))
                .andExpect(jsonPath("$.completionPercentage").value(14.0))
                .andExpect(jsonPath("$.progressStatus").value("IN_PROGRESS"));
    }

    @Test
    void noLogbookEntriesReturnsZeroHours() throws Exception {

        Fixture fixture = createFixture(
                new BigDecimal("480.00")
        );

        mockMvc.perform(
                        get(hoursUrl(fixture.internship().getId()))
                                .session(loginAndGetSession(
                                        mockMvc,
                                        fixture.intern().getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approvedHours").value(0))
                .andExpect(jsonPath("$.pendingHours").value(0))
                .andExpect(jsonPath("$.draftHours").value(0))
                .andExpect(jsonPath("$.rejectedHours").value(0))
                .andExpect(jsonPath("$.remainingHours").value(480.0))
                .andExpect(jsonPath("$.completionPercentage").value(0))
                .andExpect(jsonPath("$.progressStatus")
                        .value("NOT_STARTED"));
    }

    @Test
    void missingRequiredHoursReturnsNullProgress()
            throws Exception {

        Fixture fixture = createFixture(null);

        addEntry(
                fixture,
                1,
                "8.00",
                LogbookStatus.APPROVED
        );

        mockMvc.perform(
                        get(hoursUrl(fixture.internship().getId()))
                                .session(loginAndGetSession(
                                        mockMvc,
                                        fixture.intern().getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approvedHours").value(8.0))
                .andExpect(jsonPath("$.requiredHours").value(
                        org.hamcrest.Matchers.nullValue()
                ))
                .andExpect(jsonPath("$.remainingHours").value(
                        org.hamcrest.Matchers.nullValue()
                ))
                .andExpect(jsonPath("$.completionPercentage").value(
                        org.hamcrest.Matchers.nullValue()
                ))
                .andExpect(jsonPath("$.progressStatus")
                        .value("NOT_CONFIGURED"));
    }

    @Test
    void completionIsCappedAtOneHundredPercent()
            throws Exception {

        Fixture fixture = createFixture(
                new BigDecimal("10.00")
        );

        addEntry(fixture, 2, "8.00", LogbookStatus.APPROVED);
        addEntry(fixture, 1, "8.00", LogbookStatus.APPROVED);

        mockMvc.perform(
                        get(hoursUrl(fixture.internship().getId()))
                                .session(loginAndGetSession(
                                        mockMvc,
                                        fixture.intern().getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approvedHours").value(16.0))
                .andExpect(jsonPath("$.remainingHours").value(0))
                .andExpect(jsonPath("$.completionPercentage")
                        .value(100.0))
                .andExpect(jsonPath("$.progressStatus")
                        .value("COMPLETED"));
    }

    @Test
    void exactlyRequiredHoursReturnsCompleted()
            throws Exception {

        Fixture fixture = createFixture(
                new BigDecimal("16.00")
        );

        addEntry(fixture, 2, "8.00", LogbookStatus.APPROVED);
        addEntry(fixture, 1, "8.00", LogbookStatus.APPROVED);

        mockMvc.perform(
                        get(hoursUrl(fixture.internship().getId()))
                                .session(loginAndGetSession(
                                        mockMvc,
                                        fixture.intern().getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requiredHours").value(16.0))
                .andExpect(jsonPath("$.approvedHours").value(16.0))
                .andExpect(jsonPath("$.remainingHours").value(0))
                .andExpect(jsonPath("$.completionPercentage")
                        .value(100.0))
                .andExpect(jsonPath("$.progressStatus")
                        .value("COMPLETED"));
    }

    // =========================================================
    // ACCESS CONTROL
    // =========================================================

    @Test
    void assignedSupervisorCanViewHours() throws Exception {

        Fixture fixture = createFixture(
                new BigDecimal("480.00")
        );

        mockMvc.perform(
                        get(hoursUrl(fixture.internship().getId()))
                                .session(loginAndGetSession(
                                        mockMvc,
                                        fixture.supervisor().getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isOk());
    }

    @Test
    void adminCanViewOwnOrganisationHours() throws Exception {

        Fixture fixture = createFixture(
                new BigDecimal("480.00")
        );

        mockMvc.perform(
                        get(hoursUrl(fixture.internship().getId()))
                                .session(loginAndGetSession(
                                        mockMvc,
                                        fixture.admin().getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isOk());
    }

    @Test
    void otherOrganisationAdminCannotViewHours()
            throws Exception {

        Fixture owner = createFixture(
                new BigDecimal("480.00")
        );

        Fixture outsider = createFixture(
                new BigDecimal("480.00")
        );

        mockMvc.perform(
                        get(hoursUrl(owner.internship().getId()))
                                .session(loginAndGetSession(
                                        mockMvc,
                                        outsider.admin().getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void anotherInternCannotViewHours() throws Exception {

        Fixture owner = createFixture(
                new BigDecimal("480.00")
        );

        Fixture outsider = createFixture(
                new BigDecimal("480.00")
        );

        mockMvc.perform(
                        get(hoursUrl(owner.internship().getId()))
                                .session(loginAndGetSession(
                                        mockMvc,
                                        outsider.intern().getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void unassignedSupervisorCannotViewHours()
            throws Exception {

        Fixture fixture = createFixture(
                new BigDecimal("480.00")
        );

        User unassignedSupervisor = transactionTemplate().execute(
                status -> createUser(
                        fixture.organisation().getId(),
                        "Unassigned Hours Supervisor",
                        "unassigned-"
                                + UUID.randomUUID()
                                .toString()
                                .substring(0, 8)
                                + "@example.test",
                        UserRole.SUPERVISOR
                )
        );

        assertNotNull(unassignedSupervisor);

        mockMvc.perform(
                        get(hoursUrl(fixture.internship().getId()))
                                .session(loginAndGetSession(
                                        mockMvc,
                                        unassignedSupervisor.getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedRequestIsRejected()
            throws Exception {

        Fixture fixture = createFixture(
                new BigDecimal("480.00")
        );

        mockMvc.perform(
                        get(hoursUrl(fixture.internship().getId()))
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    void nonexistentInternshipReturnsNotFound()
            throws Exception {

        Fixture fixture = createFixture(
                new BigDecimal("480.00")
        );

        mockMvc.perform(
                        get(hoursUrl(Long.MAX_VALUE))
                                .session(loginAndGetSession(
                                        mockMvc,
                                        fixture.intern().getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isNotFound());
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
