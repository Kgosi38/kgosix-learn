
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
import za.co.kgosix.learn.entity.Organisation;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.repository.InternshipRepository;
import za.co.kgosix.learn.repository.OrganisationRepository;
import za.co.kgosix.learn.repository.UserRepository;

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
class LogbookControllerIntegrationTest {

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
            Internship internship
    ) {
    }

    // =========================================================
    // TEST DATA
    // =========================================================

    private Fixture createFixture(String suffix) {

        String unique = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        Organisation organisation = new Organisation();
        organisation.setName("Logbook API Test " + suffix);
        organisation.setContactEmail(
                "logbook-api-" + unique + "@example.test"
        );

        organisation = organisationRepository.saveAndFlush(
                organisation
        );

        User intern = userRepository.saveAndFlush(
                new User(
                        organisation.getId(),
                        "Test Intern",
                        "api-intern-" + unique + "@example.test",
                        passwordEncoder.encode(PASSWORD),
                        UserRole.INTERN
                )
        );

        User supervisor = userRepository.saveAndFlush(
                new User(
                        organisation.getId(),
                        "Test Supervisor",
                        "api-supervisor-" + unique + "@example.test",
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

        return new Fixture(intern, supervisor, internship);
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

    // =========================================================
    // REQUEST BODY
    // =========================================================

    private String requestBody(Long internshipId) {
        return """
                {
                  "internshipId": %d,
                  "entryDate": "%s",
                  "activities": "Developed and tested REST endpoints",
                  "hoursWorked": 7.50
                }
                """.formatted(internshipId, LocalDate.now());
    }

    // =========================================================
    // TEST 1: INTERN CAN CREATE LOGBOOK ENTRY
    // =========================================================

    @Test
    void internCanCreateLogbookEntry() throws Exception {

        Fixture fixture = createFixture("create");

        MockMvc mvc = mockMvc();

        MockHttpSession session = loginAndGetSession(
                mvc,
                fixture.intern()
        );

        mvc.perform(
                        post("/api/logbook-entries")
                                .session(session)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody(
                                        fixture.internship().getId()
                                ))
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath(
                        "$.internshipId"
                ).value(fixture.internship().getId()))
                .andExpect(jsonPath(
                        "$.status"
                ).value("DRAFT"));
    }

    // =========================================================
    // TEST 2: UNAUTHENTICATED REQUEST IS REJECTED
    // =========================================================

    @Test
    void unauthenticatedRequestIsRejected() throws Exception {

        Fixture fixture = createFixture("unauthenticated");

        mockMvc().perform(
                        post("/api/logbook-entries")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody(
                                        fixture.internship().getId()
                                ))
                )
                .andExpect(status().isUnauthorized());
    }

    // =========================================================
    // TEST 3: SUPERVISOR CANNOT CREATE LOGBOOK ENTRY
    // =========================================================

    @Test
    void supervisorCannotCreateLogbookEntry() throws Exception {

        Fixture fixture = createFixture("supervisor");

        MockMvc mvc = mockMvc();

        MockHttpSession session = loginAndGetSession(
                mvc,
                fixture.supervisor()
        );

        mvc.perform(
                        post("/api/logbook-entries")
                                .session(session)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody(
                                        fixture.internship().getId()
                                ))
                )
                .andExpect(status().isForbidden());
    }

    // =========================================================
    // TEST 4: INTERN CANNOT CREATE ENTRY FOR ANOTHER INTERNSHIP
    // =========================================================

    @Test
    void internCannotCreateEntryForAnotherInternship()
            throws Exception {

        Fixture fixtureA = createFixture("intern-a");
        Fixture fixtureB = createFixture("intern-b");

        MockMvc mvc = mockMvc();

        MockHttpSession session = loginAndGetSession(
                mvc,
                fixtureA.intern()
        );

        mvc.perform(
                        post("/api/logbook-entries")
                                .session(session)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody(
                                        fixtureB.internship().getId()
                                ))
                )
                .andExpect(status().isForbidden());
    }

    // =========================================================
    // TEST 5: POST WITHOUT CSRF TOKEN IS REJECTED
    // =========================================================

    @Test
    void postWithoutCsrfTokenIsRejected() throws Exception {

        Fixture fixture = createFixture("csrf");

        MockMvc mvc = mockMvc();

        MockHttpSession session = loginAndGetSession(
                mvc,
                fixture.intern()
        );

        // Deliberately omit the CSRF token from this request.
        mvc.perform(
                        post("/api/logbook-entries")
                                .session(session)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody(
                                        fixture.internship().getId()
                                ))
                )
                .andExpect(status().isForbidden());
    }
}
