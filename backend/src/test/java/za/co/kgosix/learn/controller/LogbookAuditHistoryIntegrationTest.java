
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import za.co.kgosix.learn.entity.Internship;
import za.co.kgosix.learn.entity.LogbookAuditEvent;
import za.co.kgosix.learn.entity.LogbookEntry;
import za.co.kgosix.learn.entity.Organisation;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.LogbookAuditAction;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LogbookAuditHistoryIntegrationTest {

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
            Internship internship,
            LogbookEntry entry
    ) {
    }

    private Fixture createFixture() {

        Fixture fixture = transactionTemplate().execute(status -> {

            String suffix = UUID.randomUUID()
                    .toString()
                    .substring(0, 8);

            Organisation organisation = new Organisation();

            organisation.setName("Audit API Test " + suffix);

            organisation.setContactEmail(
                    "audit-api-org-" + suffix + "@example.test"
            );

            organisation = organisationRepository.saveAndFlush(
                    organisation
            );

            organisationIds.add(organisation.getId());

            User intern = createUser(
                    organisation.getId(),
                    "Audit API Intern",
                    "intern-" + suffix + "@example.test",
                    UserRole.INTERN
            );

            User supervisor = createUser(
                    organisation.getId(),
                    "Audit API Supervisor",
                    "supervisor-" + suffix + "@example.test",
                    UserRole.SUPERVISOR
            );

            User admin = createUser(
                    organisation.getId(),
                    "Audit API Admin",
                    "admin-" + suffix + "@example.test",
                    UserRole.ADMIN
            );

            Internship internship = internshipRepository.saveAndFlush(
                    new Internship(
                            organisation.getId(),
                            intern.getId(),
                            supervisor.getId(),
                            "Audit API Internship",
                            LocalDate.now().minusDays(30),
                            null
                    )
            );

            LogbookEntry entry = logbookEntryRepository.saveAndFlush(
                    new LogbookEntry(
                            internship.getId(),
                            LocalDate.now().minusDays(1),
                            "Completed internship activities",
                            new BigDecimal("6.00")
                    )
            );

            auditRepository.saveAndFlush(
                    new LogbookAuditEvent(
                            entry.getId(),
                            intern.getId(),
                            LogbookAuditAction.CREATED,
                            null,
                            LogbookStatus.DRAFT,
                            entry.getVersion(),
                            null
                    )
            );

            return new Fixture(
                    organisation,
                    intern,
                    supervisor,
                    admin,
                    internship,
                    entry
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

    private String auditUrl(Long entryId) {
        return "/api/logbook-entries/"
                + entryId
                + "/audit-history";
    }

    // =========================================================
    // REAL SESSION LOGIN
    // =========================================================

    private MockHttpSession loginAndGetSession(User user)
            throws Exception {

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

        assertNotNull(
                session,
                "Successful login must create an authenticated session"
        );

        assertInstanceOf(MockHttpSession.class, session);

        return (MockHttpSession) session;
    }

    // =========================================================
    // TEST 1: INTERN CAN VIEW OWN HISTORY
    // =========================================================

    @Test
    void internCanViewOwnAuditHistory() throws Exception {

        Fixture fixture = createFixture();

        MockHttpSession session = loginAndGetSession(
                fixture.intern()
        );

        mockMvc.perform(
                        get(auditUrl(fixture.entry().getId()))
                                .session(session)
                )
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$[0].action")
                        .value("CREATED"))
                .andExpect(jsonPath("$[0].newStatus")
                        .value("DRAFT"))
                .andExpect(jsonPath("$[0].actorUserId")
                        .value(fixture.intern().getId()));
    }

    // =========================================================
    // TEST 2: ADMIN CAN VIEW OWN ORGANISATION HISTORY
    // =========================================================

    @Test
    void adminCanViewOwnOrganisationAuditHistory()
            throws Exception {

        Fixture fixture = createFixture();

        MockHttpSession session = loginAndGetSession(
                fixture.admin()
        );

        mockMvc.perform(
                        get(auditUrl(fixture.entry().getId()))
                                .session(session)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].action")
                        .value("CREATED"));
    }

    // =========================================================
    // TEST 3: ASSIGNED SUPERVISOR CAN VIEW HISTORY
    // =========================================================

    @Test
    void assignedSupervisorCanViewAuditHistory()
            throws Exception {

        Fixture fixture = createFixture();

        MockHttpSession session = loginAndGetSession(
                fixture.supervisor()
        );

        mockMvc.perform(
                        get(auditUrl(fixture.entry().getId()))
                                .session(session)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].action")
                        .value("CREATED"));
    }

    // =========================================================
    // TEST 4: CROSS-ORGANISATION ACCESS DENIED
    // =========================================================

    @Test
    void otherOrganisationAdminCannotViewAuditHistory()
            throws Exception {

        Fixture owner = createFixture();
        Fixture outsider = createFixture();

        MockHttpSession session = loginAndGetSession(
                outsider.admin()
        );

        mockMvc.perform(
                        get(auditUrl(owner.entry().getId()))
                                .session(session)
                )
                .andExpect(status().isForbidden());
    }

    // =========================================================
    // TEST 5: UNASSIGNED SUPERVISOR DENIED
    // =========================================================

    @Test
    void unassignedSupervisorCannotViewAuditHistory()
            throws Exception {

        Fixture fixture = createFixture();

        User unassignedSupervisor = transactionTemplate()
                .execute(status -> createUser(
                        fixture.organisation().getId(),
                        "Unassigned Supervisor",
                        "unassigned-"
                                + UUID.randomUUID()
                                .toString()
                                .substring(0, 8)
                                + "@example.test",
                        UserRole.SUPERVISOR
                ));

        assertNotNull(unassignedSupervisor);

        MockHttpSession session = loginAndGetSession(
                unassignedSupervisor
        );

        mockMvc.perform(
                        get(auditUrl(fixture.entry().getId()))
                                .session(session)
                )
                .andExpect(status().isForbidden());
    }

    // =========================================================
    // TEST 6: UNAUTHENTICATED REQUEST DENIED
    // =========================================================

    @Test
    void unauthenticatedRequestIsDenied() throws Exception {

        Fixture fixture = createFixture();

        mockMvc.perform(
                        get(auditUrl(fixture.entry().getId()))
                )
                .andExpect(status().isUnauthorized());
    }

    // =========================================================
    // TEST 7: NONEXISTENT ENTRY RETURNS 404
    // =========================================================

    @Test
    void nonexistentEntryReturnsNotFound() throws Exception {

        Fixture fixture = createFixture();

        MockHttpSession session = loginAndGetSession(
                fixture.intern()
        );

        mockMvc.perform(
                        get(auditUrl(Long.MAX_VALUE))
                                .session(session)
                )
                .andExpect(status().isNotFound());
    }

    // =========================================================
    // TEST 8: AUDIT HISTORY IS CHRONOLOGICAL
    // =========================================================

    @Test
    void auditHistoryIsReturnedInChronologicalOrder()
            throws Exception {

        Fixture fixture = createFixture();

        transactionTemplate().executeWithoutResult(status -> {

            auditRepository.saveAndFlush(
                    new LogbookAuditEvent(
                            fixture.entry().getId(),
                            fixture.intern().getId(),
                            LogbookAuditAction.UPDATED,
                            LogbookStatus.DRAFT,
                            LogbookStatus.DRAFT,
                            1L,
                            null
                    )
            );

            auditRepository.saveAndFlush(
                    new LogbookAuditEvent(
                            fixture.entry().getId(),
                            fixture.intern().getId(),
                            LogbookAuditAction.SUBMITTED,
                            LogbookStatus.DRAFT,
                            LogbookStatus.SUBMITTED,
                            2L,
                            null
                    )
            );
        });

        MockHttpSession session = loginAndGetSession(
                fixture.intern()
        );

        mockMvc.perform(
                        get(auditUrl(fixture.entry().getId()))
                                .session(session)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].action").value("CREATED"))
                .andExpect(jsonPath("$[1].action").value("UPDATED"))
                .andExpect(jsonPath("$[2].action").value("SUBMITTED"));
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
