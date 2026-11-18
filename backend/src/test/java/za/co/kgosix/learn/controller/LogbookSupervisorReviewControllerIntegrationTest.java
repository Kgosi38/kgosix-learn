
package za.co.kgosix.learn.controller;

import jakarta.servlet.http.HttpSession;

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
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import za.co.kgosix.learn.entity.Internship;
import za.co.kgosix.learn.entity.LogbookEntry;
import za.co.kgosix.learn.entity.Organisation;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.repository.InternshipRepository;
import za.co.kgosix.learn.repository.LogbookEntryRepository;
import za.co.kgosix.learn.repository.OrganisationRepository;
import za.co.kgosix.learn.repository.UserRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class LogbookSupervisorReviewControllerIntegrationTest {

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
    private PasswordEncoder passwordEncoder;

    private MockMvc mockMvc() {
        return MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    private record Fixture(
            User intern,
            User supervisor,
            User otherSupervisor,
            LogbookEntry entry
    ) {
    }

    // =========================================================
    // TEST DATA
    // =========================================================

    private Fixture createFixture(String label) {

        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        Organisation organisation = new Organisation();

        organisation.setName(
                "Review API " + label + " " + suffix
        );

        organisation.setContactEmail(
                "review-org-" + suffix + "@example.test"
        );

        organisation = organisationRepository.saveAndFlush(
                organisation
        );

        User intern = createUser(
                organisation.getId(),
                "Intern",
                UserRole.INTERN,
                suffix
        );

        User supervisor = createUser(
                organisation.getId(),
                "Assigned Supervisor",
                UserRole.SUPERVISOR,
                suffix
        );

        User otherSupervisor = createUser(
                organisation.getId(),
                "Unassigned Supervisor",
                UserRole.SUPERVISOR,
                suffix
        );

        Internship internship = internshipRepository.saveAndFlush(
                new Internship(
                        organisation.getId(),
                        intern.getId(),
                        supervisor.getId(),
                        "Software Development Internship",
                        LocalDate.now().minusDays(30),
                        null
                )
        );

        LogbookEntry entry = new LogbookEntry(
                internship.getId(),
                LocalDate.now().minusDays(1),
                "Developed and tested REST endpoints",
                new BigDecimal("7.50")
        );

        entry.submit();

        entry = logbookEntryRepository.saveAndFlush(entry);

        return new Fixture(
                intern,
                supervisor,
                otherSupervisor,
                entry
        );
    }

    private User createUser(
            Long organisationId,
            String name,
            UserRole role,
            String suffix
    ) {

        String email = name.toLowerCase()
                .replace(" ", "-")
                + "-"
                + suffix
                + "@example.test";

        return userRepository.saveAndFlush(
                new User(
                        organisationId,
                        name,
                        email,
                        passwordEncoder.encode(PASSWORD),
                        role
                )
        );
    }

    // =========================================================
    // SESSION AUTHENTICATION
    // =========================================================

    private MockHttpSession loginAndGetSession(
            MockMvc mvc,
            User user
    ) throws Exception {

        String loginBody = """
                {
                  "email": "%s",
                  "password": "%s"
                }
                """.formatted(
                user.getEmail(),
                PASSWORD
        );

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

    private String approveUrl(Long entryId) {
        return "/api/logbook-entries/" + entryId + "/approve";
    }

    private String rejectUrl(Long entryId) {
        return "/api/logbook-entries/" + entryId + "/reject";
    }

    // =========================================================
    // TEST 1: ASSIGNED SUPERVISOR CAN APPROVE
    // =========================================================

    @Test
    void assignedSupervisorCanApproveEntry() throws Exception {

        Fixture fixture = createFixture("approve");

        MockMvc mvc = mockMvc();
        MockHttpSession session = loginAndGetSession(
                mvc,
                fixture.supervisor()
        );

        mvc.perform(
                        post(approveUrl(fixture.entry().getId()))
                                .session(session)
                                .with(csrf())
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.reviewedAt").isNotEmpty());
    }

    // =========================================================
    // TEST 2: SUPERVISOR CAN REJECT WITH FEEDBACK
    // =========================================================

    @Test
    void assignedSupervisorCanRejectWithFeedback()
            throws Exception {

        Fixture fixture = createFixture("reject");

        MockMvc mvc = mockMvc();
        MockHttpSession session = loginAndGetSession(
                mvc,
                fixture.supervisor()
        );

        mvc.perform(
                        post(rejectUrl(fixture.entry().getId()))
                                .session(session)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "feedback": "Please add more details."
                                        }
                                        """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.supervisorFeedback")
                        .value("Please add more details."));
    }

    // =========================================================
    // TEST 3: INTERN CANNOT APPROVE
    // =========================================================

    @Test
    void internCannotApproveEntry() throws Exception {

        Fixture fixture = createFixture("intern-approve");

        MockMvc mvc = mockMvc();
        MockHttpSession session = loginAndGetSession(
                mvc,
                fixture.intern()
        );

        mvc.perform(
                        post(approveUrl(fixture.entry().getId()))
                                .session(session)
                                .with(csrf())
                )
                .andExpect(status().isForbidden());
    }

    // =========================================================
    // TEST 4: INTERN CANNOT REJECT
    // =========================================================

    @Test
    void internCannotRejectEntry() throws Exception {

        Fixture fixture = createFixture("intern-reject");

        MockMvc mvc = mockMvc();
        MockHttpSession session = loginAndGetSession(
                mvc,
                fixture.intern()
        );

        mvc.perform(
                        post(rejectUrl(fixture.entry().getId()))
                                .session(session)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "feedback": "Not authorised"
                                        }
                                        """)
                )
                .andExpect(status().isForbidden());
    }

    // =========================================================
    // TEST 5: UNASSIGNED SUPERVISOR CANNOT APPROVE
    // =========================================================

    @Test
    void unassignedSupervisorCannotApproveEntry()
            throws Exception {

        Fixture fixture = createFixture("unassigned");

        MockMvc mvc = mockMvc();
        MockHttpSession session = loginAndGetSession(
                mvc,
                fixture.otherSupervisor()
        );

        mvc.perform(
                        post(approveUrl(fixture.entry().getId()))
                                .session(session)
                                .with(csrf())
                )
                .andExpect(status().isForbidden());
    }

    // =========================================================
    // TEST 6: CROSS-ORGANISATION REJECTION DENIED
    // =========================================================

    @Test
    void crossOrganisationSupervisorCannotRejectEntry()
            throws Exception {

        Fixture fixtureA = createFixture("organisation-a");
        Fixture fixtureB = createFixture("organisation-b");

        MockMvc mvc = mockMvc();
        MockHttpSession session = loginAndGetSession(
                mvc,
                fixtureA.supervisor()
        );

        mvc.perform(
                        post(rejectUrl(fixtureB.entry().getId()))
                                .session(session)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "feedback": "Not authorised"
                                        }
                                        """)
                )
                .andExpect(status().isForbidden());
    }

    // =========================================================
    // TEST 7: APPROVAL WITHOUT CSRF IS REJECTED
    // =========================================================

    @Test
    void approvalWithoutCsrfIsRejected() throws Exception {

        Fixture fixture = createFixture("csrf");

        MockMvc mvc = mockMvc();

        // Login requires a valid CSRF token.
        MockHttpSession session = loginAndGetSession(
                mvc,
                fixture.supervisor()
        );

        // Deliberately omit CSRF from the approval request.
        mvc.perform(
                        post(approveUrl(fixture.entry().getId()))
                                .session(session)
                )
                .andExpect(status().isForbidden());
    }

    // =========================================================
    // TEST 8: REJECTION WITHOUT FEEDBACK IS INVALID
    // =========================================================

    @Test
    void rejectionWithoutFeedbackIsRejected()
            throws Exception {

        Fixture fixture = createFixture("feedback");

        MockMvc mvc = mockMvc();
        MockHttpSession session = loginAndGetSession(
                mvc,
                fixture.supervisor()
        );

        mvc.perform(
                        post(rejectUrl(fixture.entry().getId()))
                                .session(session)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "feedback": ""
                                        }
                                        """)
                )
                .andExpect(status().isBadRequest());
    }

    // =========================================================
    // TEST 9: DUPLICATE APPROVAL IS REJECTED
    // =========================================================

    @Test
    void cannotApproveEntryTwice() throws Exception {

        Fixture fixture = createFixture("duplicate");

        MockMvc mvc = mockMvc();
        MockHttpSession session = loginAndGetSession(
                mvc,
                fixture.supervisor()
        );

        mvc.perform(
                        post(approveUrl(fixture.entry().getId()))
                                .session(session)
                                .with(csrf())
                )
                .andExpect(status().isOk());

        mvc.perform(
                        post(approveUrl(fixture.entry().getId()))
                                .session(session)
                                .with(csrf())
                )
                .andExpect(status().isConflict());
    }

    // =========================================================
    // TEST 10: UNAUTHENTICATED APPROVAL IS REJECTED
    // =========================================================

    @Test
    void unauthenticatedApprovalIsRejected()
            throws Exception {

        Fixture fixture = createFixture("unauthenticated");

        mockMvc().perform(
                        post(approveUrl(fixture.entry().getId()))
                                .with(csrf())
                )
                .andExpect(status().isUnauthorized());
    }
}
