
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
class LogbookSubmissionControllerIntegrationTest {

    private static final String PASSWORD = "TestPassword123!";
    private static final String LOGIN_URL = "/api/auth/login";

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

    // =========================================================
    // TEST FIXTURES
    // =========================================================

    private record Fixture(
            User intern,
            User supervisor,
            LogbookEntry entry
    ) {}

    private Fixture createFixture(String label) {

        // Keep test emails short enough for login validation.
        String unique = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        Organisation organisation = new Organisation();
        organisation.setName(
                "Submission API Test " + label + " " + unique
        );
        organisation.setContactEmail(
                "submit-org-" + unique + "@example.test"
        );

        organisation = organisationRepository.saveAndFlush(
                organisation
        );

        User intern = userRepository.saveAndFlush(
                new User(
                        organisation.getId(),
                        "Test Intern",
                        "submit-intern-" + unique + "@example.test",
                        passwordEncoder.encode(PASSWORD),
                        UserRole.INTERN
                )
        );

        User supervisor = userRepository.saveAndFlush(
                new User(
                        organisation.getId(),
                        "Test Supervisor",
                        "submit-supervisor-" + unique + "@example.test",
                        passwordEncoder.encode(PASSWORD),
                        UserRole.SUPERVISOR
                )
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

        LogbookEntry entry = logbookEntryRepository.saveAndFlush(
                new LogbookEntry(
                        internship.getId(),
                        LocalDate.now().minusDays(1),
                        "Developed and tested REST API endpoints",
                        new BigDecimal("7.50")
                )
        );

        return new Fixture(intern, supervisor, entry);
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
                        post(LOGIN_URL)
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

    private String endpoint(Long entryId) {
        return "/api/logbook-entries/" + entryId + "/submit";
    }

    // =========================================================
    // TEST 1: INTERN CAN SUBMIT OWN DRAFT
    // =========================================================

    @Test
    void internCanSubmitOwnDraftEntry() throws Exception {

        Fixture fixture = createFixture("success");

        MockMvc mvc = mockMvc();
        MockHttpSession internSession = loginAndGetSession(
                mvc,
                fixture.intern()
        );

        mvc.perform(
                        post(endpoint(fixture.entry().getId()))
                                .session(internSession)
                                .with(csrf())
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(fixture.entry().getId()))
                .andExpect(jsonPath("$.status")
                        .value("SUBMITTED"));
    }

    // =========================================================
    // TEST 2: UNAUTHENTICATED SUBMISSION IS REJECTED
    // =========================================================

    @Test
    void unauthenticatedSubmissionIsRejected() throws Exception {

        Fixture fixture = createFixture("unauthenticated");

        MockMvc mvc = mockMvc();

        mvc.perform(
                        post(endpoint(fixture.entry().getId()))
                                .with(csrf())
                )
                .andExpect(status().isUnauthorized());
    }

    // =========================================================
    // TEST 3: SUPERVISOR CANNOT SUBMIT AN ENTRY
    // =========================================================

    @Test
    void supervisorCannotSubmitLogbookEntry() throws Exception {

        Fixture fixture = createFixture("supervisor");

        MockMvc mvc = mockMvc();
        MockHttpSession supervisorSession = loginAndGetSession(
                mvc,
                fixture.supervisor()
        );

        mvc.perform(
                        post(endpoint(fixture.entry().getId()))
                                .session(supervisorSession)
                                .with(csrf())
                )
                .andExpect(status().isForbidden());
    }

    // =========================================================
    // TEST 4: INTERN CANNOT SUBMIT ANOTHER INTERN'S ENTRY
    // =========================================================

    @Test
    void internCannotSubmitAnotherInternsEntry() throws Exception {

        Fixture fixtureA = createFixture("intern-a");
        Fixture fixtureB = createFixture("intern-b");

        MockMvc mvc = mockMvc();
        MockHttpSession internSession = loginAndGetSession(
                mvc,
                fixtureA.intern()
        );

        mvc.perform(
                        post(endpoint(fixtureB.entry().getId()))
                                .session(internSession)
                                .with(csrf())
                )
                .andExpect(status().isForbidden());
    }

    // =========================================================
    // TEST 5: SUBMISSION WITHOUT CSRF TOKEN IS REJECTED
    // =========================================================

    @Test
    void submissionWithoutCsrfTokenIsRejected() throws Exception {

        Fixture fixture = createFixture("csrf");

        MockMvc mvc = mockMvc();

        // Authenticate first using a valid CSRF token.
        MockHttpSession internSession = loginAndGetSession(
                mvc,
                fixture.intern()
        );

        // Deliberately omit the CSRF token on submission.
        mvc.perform(
                        post(endpoint(fixture.entry().getId()))
                                .session(internSession)
                )
                .andExpect(status().isForbidden());
    }

    // =========================================================
    // TEST 6: CANNOT SUBMIT THE SAME ENTRY TWICE
    // =========================================================

    @Test
    void cannotSubmitSameEntryTwice() throws Exception {

        Fixture fixture = createFixture("duplicate");

        MockMvc mvc = mockMvc();
        MockHttpSession internSession = loginAndGetSession(
                mvc,
                fixture.intern()
        );

        // First submission succeeds.
        mvc.perform(
                        post(endpoint(fixture.entry().getId()))
                                .session(internSession)
                                .with(csrf())
                )
                .andExpect(status().isOk());

        // Second submission using the same session is rejected.
        mvc.perform(
                        post(endpoint(fixture.entry().getId()))
                                .session(internSession)
                                .with(csrf())
                )
                .andExpect(status().isConflict());
    }
}
