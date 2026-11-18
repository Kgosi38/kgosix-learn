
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

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class LogbookVisibilityIntegrationTest {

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

    // =========================================================
    // MOCK MVC
    // =========================================================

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
            User admin,
            Internship internship
    ) {}

    private Fixture createFixture(String label) {

        // Short UUID prevents test emails from becoming too long.
        String unique = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        Organisation organisation = new Organisation();

        organisation.setName(
                "Visibility Test " + label + " " + unique
        );

        organisation.setContactEmail(
                "visibility-org-" + unique + "@example.test"
        );

        organisation = organisationRepository.saveAndFlush(
                organisation
        );

        // Create intern
        User intern = userRepository.saveAndFlush(
                new User(
                        organisation.getId(),
                        "Test Intern",
                        "visibility-intern-" + unique + "@example.test",
                        passwordEncoder.encode(PASSWORD),
                        UserRole.INTERN
                )
        );

        // Create supervisor
        User supervisor = userRepository.saveAndFlush(
                new User(
                        organisation.getId(),
                        "Test Supervisor",
                        "visibility-supervisor-" + unique + "@example.test",
                        passwordEncoder.encode(PASSWORD),
                        UserRole.SUPERVISOR
                )
        );

        // Create organisation administrator
        User admin = userRepository.saveAndFlush(
                new User(
                        organisation.getId(),
                        "Test Admin",
                        "visibility-admin-" + unique + "@example.test",
                        passwordEncoder.encode(PASSWORD),
                        UserRole.ADMIN
                )
        );

        // Create internship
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

        // Create a draft logbook entry
        logbookEntryRepository.saveAndFlush(
                new LogbookEntry(
                        internship.getId(),
                        LocalDate.now().minusDays(1),
                        "Developed Java REST endpoints",
                        new BigDecimal("7.50")
                )
        );

        return new Fixture(
                intern,
                supervisor,
                admin,
                internship
        );
    }

    // =========================================================
    // SESSION-BASED AUTHENTICATION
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

        assertInstanceOf(
                MockHttpSession.class,
                session
        );

        return (MockHttpSession) session;
    }

    // =========================================================
    // LOGBOOK ENDPOINT
    // =========================================================

    private String endpoint(Long internshipId) {
        return "/api/logbook-entries/internship/" + internshipId;
    }

    // =========================================================
    // TEST 1: INTERN CAN VIEW OWN LOGBOOK
    // =========================================================

    @Test
    void internCanViewOwnLogbook() throws Exception {

        Fixture fixture = createFixture("own");

        MockMvc mvc = mockMvc();

        MockHttpSession internSession = loginAndGetSession(
                mvc,
                fixture.intern()
        );

        mvc.perform(
                        get(endpoint(fixture.internship().getId()))
                                .session(internSession)
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$[0].internshipId")
                                .value(fixture.internship().getId())
                )
                .andExpect(
                        jsonPath("$[0].status")
                                .value("DRAFT")
                );
    }

    // =========================================================
    // TEST 2: INTERN CANNOT VIEW ANOTHER LOGBOOK
    // =========================================================

    @Test
    void internCannotViewAnotherInternship() throws Exception {

        Fixture fixtureA = createFixture("intern-a");
        Fixture fixtureB = createFixture("intern-b");

        MockMvc mvc = mockMvc();

        MockHttpSession internSession = loginAndGetSession(
                mvc,
                fixtureA.intern()
        );

        mvc.perform(
                        get(endpoint(fixtureB.internship().getId()))
                                .session(internSession)
                )
                .andExpect(status().isForbidden());
    }

    // =========================================================
    // TEST 3: ASSIGNED SUPERVISOR CAN VIEW LOGBOOK
    // =========================================================

    @Test
    void assignedSupervisorCanViewLogbook() throws Exception {

        Fixture fixture = createFixture("supervisor");

        MockMvc mvc = mockMvc();

        MockHttpSession supervisorSession = loginAndGetSession(
                mvc,
                fixture.supervisor()
        );

        mvc.perform(
                        get(endpoint(fixture.internship().getId()))
                                .session(supervisorSession)
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.length()").value(1)
                );
    }

    // =========================================================
    // TEST 4: UNASSIGNED SUPERVISOR CANNOT VIEW LOGBOOK
    // =========================================================

    @Test
    void unassignedSupervisorCannotViewLogbook() throws Exception {

        Fixture fixtureA = createFixture("supervisor-a");
        Fixture fixtureB = createFixture("supervisor-b");

        MockMvc mvc = mockMvc();

        MockHttpSession supervisorSession = loginAndGetSession(
                mvc,
                fixtureA.supervisor()
        );

        mvc.perform(
                        get(endpoint(fixtureB.internship().getId()))
                                .session(supervisorSession)
                )
                .andExpect(status().isForbidden());
    }

    // =========================================================
    // TEST 5: ADMIN CAN VIEW OWN ORGANISATION LOGBOOK
    // =========================================================

    @Test
    void organisationAdminCanViewOwnOrganisationLogbook()
            throws Exception {

        Fixture fixture = createFixture("admin");

        MockMvc mvc = mockMvc();

        MockHttpSession adminSession = loginAndGetSession(
                mvc,
                fixture.admin()
        );

        mvc.perform(
                        get(endpoint(fixture.internship().getId()))
                                .session(adminSession)
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.length()").value(1)
                );
    }

    // =========================================================
    // TEST 6: ADMIN CANNOT VIEW ANOTHER ORGANISATION LOGBOOK
    // =========================================================

    @Test
    void organisationAdminCannotViewOtherOrganisationLogbook()
            throws Exception {

        Fixture fixtureA = createFixture("admin-a");
        Fixture fixtureB = createFixture("admin-b");

        MockMvc mvc = mockMvc();

        MockHttpSession adminSession = loginAndGetSession(
                mvc,
                fixtureA.admin()
        );

        mvc.perform(
                        get(endpoint(fixtureB.internship().getId()))
                                .session(adminSession)
                )
                .andExpect(status().isForbidden());
    }
}
