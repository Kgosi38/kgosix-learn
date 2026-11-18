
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

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class InternshipControllerIntegrationTest {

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
    private PasswordEncoder passwordEncoder;

    private MockMvc mockMvc() {
        return MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    private record Fixture(
            Organisation organisation,
            User admin,
            User intern,
            User supervisor,
            Internship internship
    ) {}

    private Fixture createFixture(String suffix) {

        String unique = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        Organisation organisation = new Organisation();
        organisation.setName("Internship Test " + suffix);
        organisation.setContactEmail(
                "internship-" + unique + "@example.test"
        );

        organisation = organisationRepository.saveAndFlush(
                organisation
        );

        User admin = createUser(
                organisation.getId(),
                "Test Admin",
                "admin-" + unique + "@example.test",
                UserRole.ADMIN
        );

        User intern = createUser(
                organisation.getId(),
                "Test Intern",
                "intern-" + unique + "@example.test",
                UserRole.INTERN
        );

        User supervisor = createUser(
                organisation.getId(),
                "Test Supervisor",
                "supervisor-" + unique + "@example.test",
                UserRole.SUPERVISOR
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

        return new Fixture(
                organisation,
                admin,
                intern,
                supervisor,
                internship
        );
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

    private String createInternshipBody(
            Long organisationId,
            Long internId,
            Long supervisorId
    ) {
        return """
                {
                  "organisationId": %d,
                  "internId": %d,
                  "supervisorId": %d,
                  "title": "Backend Development Internship",
                  "startDate": "%s"
                }
                """.formatted(
                organisationId,
                internId,
                supervisorId,
                LocalDate.now()
        );
    }

    // =========================================================
    // SESSION-BASED AUTHENTICATION
    // =========================================================

    private String loginBody(User user) {
        return """
                {
                  "email": "%s",
                  "password": "%s"
                }
                """.formatted(
                user.getEmail(),
                PASSWORD
        );
    }

    private MockHttpSession loginAndGetSession(
            MockMvc mvc,
            User user
    ) throws Exception {

        MvcResult result = mvc.perform(
                        post(LOGIN_URL)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(loginBody(user))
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
    // TEST 1: ADMIN CREATES INTERNSHIP
    // =========================================================

    @Test
    void adminCanCreateInternshipForOwnOrganisation()
            throws Exception {

        Fixture fixture = createFixture("own-org");

        MockMvc mvc = mockMvc();
        MockHttpSession session = loginAndGetSession(
                mvc, fixture.admin()
        );

        mvc.perform(
                        post("/api/internships")
                                .session(session)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(createInternshipBody(
                                        fixture.organisation().getId(),
                                        fixture.intern().getId(),
                                        fixture.supervisor().getId()
                                ))
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.organisationId")
                        .value(fixture.organisation().getId()));
    }

    // =========================================================
    // TEST 2: ADMIN CANNOT CREATE FOR ANOTHER ORGANISATION
    // =========================================================

    @Test
    void adminCannotCreateInternshipForAnotherOrganisation()
            throws Exception {

        Fixture fixtureA = createFixture("company-a");
        Fixture fixtureB = createFixture("company-b");

        MockMvc mvc = mockMvc();
        MockHttpSession session = loginAndGetSession(
                mvc, fixtureA.admin()
        );

        mvc.perform(
                        post("/api/internships")
                                .session(session)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(createInternshipBody(
                                        fixtureB.organisation().getId(),
                                        fixtureB.intern().getId(),
                                        fixtureB.supervisor().getId()
                                ))
                )
                .andExpect(status().isForbidden());
    }

    // =========================================================
    // TEST 3: ADMIN CANNOT ASSIGN EXTERNAL INTERN
    // =========================================================

    @Test
    void adminCannotAssignInternFromAnotherOrganisation()
            throws Exception {

        Fixture fixtureA = createFixture("assign-a");
        Fixture fixtureB = createFixture("assign-b");

        MockMvc mvc = mockMvc();
        MockHttpSession session = loginAndGetSession(
                mvc, fixtureA.admin()
        );

        mvc.perform(
                        post("/api/internships")
                                .session(session)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(createInternshipBody(
                                        fixtureA.organisation().getId(),
                                        fixtureB.intern().getId(),
                                        fixtureA.supervisor().getId()
                                ))
                )
                .andExpect(status().isBadRequest());
    }

    // =========================================================
    // TEST 4: ADMIN CANNOT ASSIGN EXTERNAL SUPERVISOR
    // =========================================================

    @Test
    void adminCannotAssignSupervisorFromAnotherOrganisation()
            throws Exception {

        Fixture fixtureA = createFixture("supervisor-a");
        Fixture fixtureB = createFixture("supervisor-b");

        MockMvc mvc = mockMvc();
        MockHttpSession session = loginAndGetSession(
                mvc, fixtureA.admin()
        );

        mvc.perform(
                        post("/api/internships")
                                .session(session)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(createInternshipBody(
                                        fixtureA.organisation().getId(),
                                        fixtureA.intern().getId(),
                                        fixtureB.supervisor().getId()
                                ))
                )
                .andExpect(status().isBadRequest());
    }

    // =========================================================
    // TEST 5: ADMIN SEES OWN ORGANISATION ONLY
    // =========================================================

    @Test
    void adminOnlySeesOwnOrganisationInternships()
            throws Exception {

        Fixture fixtureA = createFixture("view-a");
        Fixture fixtureB = createFixture("view-b");

        MockMvc mvc = mockMvc();
        MockHttpSession session = loginAndGetSession(
                mvc, fixtureA.admin()
        );

        mvc.perform(
                        get("/api/internships/mine")
                                .session(session)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$[?(@.id == %d)]".formatted(
                                fixtureA.internship().getId()
                        )
                ).exists())
                .andExpect(jsonPath(
                        "$[?(@.id == %d)]".formatted(
                                fixtureB.internship().getId()
                        )
                ).doesNotExist());
    }

    // =========================================================
    // TEST 6: INTERN SEES ASSIGNED INTERNSHIPS ONLY
    // =========================================================

    @Test
    void internOnlySeesAssignedInternships()
            throws Exception {

        Fixture fixtureA = createFixture("intern-view-a");
        Fixture fixtureB = createFixture("intern-view-b");

        MockMvc mvc = mockMvc();
        MockHttpSession session = loginAndGetSession(
                mvc, fixtureA.intern()
        );

        mvc.perform(
                        get("/api/internships/mine")
                                .session(session)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$[?(@.id == %d)]".formatted(
                                fixtureA.internship().getId()
                        )
                ).exists())
                .andExpect(jsonPath(
                        "$[?(@.id == %d)]".formatted(
                                fixtureB.internship().getId()
                        )
                ).doesNotExist());
    }

    // =========================================================
    // TEST 7: SUPERVISOR SEES ASSIGNED INTERNSHIPS ONLY
    // =========================================================

    @Test
    void supervisorOnlySeesAssignedInternships()
            throws Exception {

        Fixture fixtureA = createFixture("supervisor-view-a");
        Fixture fixtureB = createFixture("supervisor-view-b");

        MockMvc mvc = mockMvc();
        MockHttpSession session = loginAndGetSession(
                mvc, fixtureA.supervisor()
        );

        mvc.perform(
                        get("/api/internships/mine")
                                .session(session)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$[?(@.id == %d)]".formatted(
                                fixtureA.internship().getId()
                        )
                ).exists())
                .andExpect(jsonPath(
                        "$[?(@.id == %d)]".formatted(
                                fixtureB.internship().getId()
                        )
                ).doesNotExist());
    }

    // =========================================================
    // TEST 8: DISABLED ADMIN CANNOT AUTHENTICATE
    // =========================================================

    @Test
    void disabledAdminCannotCreateInternship()
            throws Exception {

        Fixture fixture = createFixture("disabled-admin");

        fixture.admin().setEnabled(false);
        userRepository.saveAndFlush(fixture.admin());

        MockMvc mvc = mockMvc();

        // Disabled users must not receive authenticated sessions.
        mvc.perform(
                        post(LOGIN_URL)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(loginBody(fixture.admin()))
                )
                .andExpect(status().isUnauthorized());
    }

    // =========================================================
    // TEST 9: UNAUTHENTICATED USER CANNOT CREATE
    // =========================================================

    @Test
    void unauthenticatedUserCannotCreateInternship()
            throws Exception {

        Fixture fixture = createFixture("unauthenticated");

        MockMvc mvc = mockMvc();

        mvc.perform(
                        post("/api/internships")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(createInternshipBody(
                                        fixture.organisation().getId(),
                                        fixture.intern().getId(),
                                        fixture.supervisor().getId()
                                ))
                )
                .andExpect(status().isUnauthorized());
    }

    // =========================================================
    // TEST 10: INTERN CANNOT CREATE INTERNSHIP
    // =========================================================

    @Test
    void internCannotCreateInternship()
            throws Exception {

        Fixture fixture = createFixture("intern-create");

        MockMvc mvc = mockMvc();
        MockHttpSession session = loginAndGetSession(
                mvc, fixture.intern()
        );

        mvc.perform(
                        post("/api/internships")
                                .session(session)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(createInternshipBody(
                                        fixture.organisation().getId(),
                                        fixture.intern().getId(),
                                        fixture.supervisor().getId()
                                ))
                )
                .andExpect(status().isForbidden());
    }
}
