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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class InternshipProgressDashboardControllerIntegrationTest {

    private static final String PASSWORD = "TestPassword123!";

    private static final String DASHBOARD_URL =
            "/api/internships/progress-dashboard";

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


    private MockHttpSession loginAndGetSession(MockMvc mvc, User user)
            throws Exception {

        String loginBody = """
                {
                  "email": "%s",
                  "password": "%s"
                }
                """.formatted(user.getEmail(), PASSWORD);

        MvcResult result = mvc.perform(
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

    private record Fixture(
            Organisation organisation,
            User admin,
            User intern,
            User supervisor,
            Internship internship
    ) {
    }

    private User createUser(
            Long organisationId,
            String name,
            String email,
            UserRole role
    ) {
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

    private Fixture createFixture(
            String suffix,
            BigDecimal requiredHours
    ) {
        String unique = UUID.randomUUID().toString().substring(0, 8);

        Organisation organisation = new Organisation();
        organisation.setName("Dashboard Test " + suffix);
        organisation.setContactEmail(
                "dashboard-" + unique + "@example.test"
        );

        organisation = organisationRepository.saveAndFlush(
                organisation
        );

        User admin = createUser(
                organisation.getId(),
                "Dashboard Admin",
                "admin-" + unique + "@example.test",
                UserRole.ADMIN
        );

        User intern = createUser(
                organisation.getId(),
                "Dashboard Intern",
                "intern-" + unique + "@example.test",
                UserRole.INTERN
        );

        User supervisor = createUser(
                organisation.getId(),
                "Dashboard Supervisor",
                "supervisor-" + unique + "@example.test",
                UserRole.SUPERVISOR
        );

        Internship internship = internshipRepository.saveAndFlush(
                new Internship(
                        organisation.getId(),
                        intern.getId(),
                        supervisor.getId(),
                        "Software Development Internship",
                        LocalDate.now().minusDays(60),
                        null,
                        requiredHours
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

    private void createEntry(
            Long internshipId,
            int daysAgo,
            String hours,
            boolean approved
    ) {
        LogbookEntry entry = new LogbookEntry(
                internshipId,
                LocalDate.now().minusDays(daysAgo),
                "Completed internship activities",
                new BigDecimal(hours)
        );

        entry.submit();

        if (approved) {
            entry.approve();
        }

        logbookEntryRepository.saveAndFlush(entry);
    }

    private void createApprovedEntries(
            Long internshipId,
            int startingDaysAgo,
            int numberOfDays,
            String hoursPerDay
    ) {
        for (int i = 0; i < numberOfDays; i++) {
            createEntry(
                    internshipId,
                    startingDaysAgo - i,
                    hoursPerDay,
                    true
            );
        }
    }

    @Test
    void adminCanViewOwnOrganisationDashboard()
            throws Exception {

        Fixture fixture = createFixture(
                "own-organisation",
                new BigDecimal("200.00")
        );


        MockMvc mvc = mockMvc();
        MockHttpSession adminSession = loginAndGetSession(mvc, fixture.admin());

        mvc.perform(
                        get(DASHBOARD_URL)
                                .session(adminSession)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.internshipId == "
                        + fixture.internship().getId()
                        + ")]").exists());
    }

    @Test
    void dashboardContainsCorrectInternshipDetails()
            throws Exception {

        Fixture fixture = createFixture(
                "details",
                new BigDecimal("200.00")
        );


        MockMvc mvc = mockMvc();
        MockHttpSession adminSession = loginAndGetSession(mvc, fixture.admin());

        mvc.perform(
                        get(DASHBOARD_URL)
                                .session(adminSession)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].internshipId")
                        .value(fixture.internship().getId()))
                .andExpect(jsonPath("$[0].organisationId")
                        .value(fixture.organisation().getId()))
                .andExpect(jsonPath("$[0].internId")
                        .value(fixture.intern().getId()))
                .andExpect(jsonPath("$[0].internName")
                        .value("Dashboard Intern"))
                .andExpect(jsonPath("$[0].supervisorId")
                        .value(fixture.supervisor().getId()))
                .andExpect(jsonPath("$[0].supervisorName")
                        .value("Dashboard Supervisor"))
                .andExpect(jsonPath("$[0].internshipTitle")
                        .value("Software Development Internship"));
    }

    @Test
    void dashboardCalculatesProgressCorrectly()
            throws Exception {

        Fixture fixture = createFixture(
                "progress",
                new BigDecimal("100.00")
        );

        Long internshipId = fixture.internship().getId();

        // 5 days x 8 hours = 40 approved hours.
        createApprovedEntries(
                internshipId,
                15,
                5,
                "8.00"
        );

        // Pending hours must not increase completion.
        createEntry(
                internshipId,
                9,
                "6.00",
                false
        );


        MockMvc mvc = mockMvc();
        MockHttpSession adminSession = loginAndGetSession(mvc, fixture.admin());

        mvc.perform(
                        get(DASHBOARD_URL)
                                .session(adminSession)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].requiredHours")
                        .value(100.0))
                .andExpect(jsonPath("$[0].approvedHours")
                        .value(40.0))
                .andExpect(jsonPath("$[0].pendingHours")
                        .value(6.0))
                .andExpect(jsonPath("$[0].remainingHours")
                        .value(60.0))
                .andExpect(jsonPath("$[0].completionPercentage")
                        .value(40.0))
                .andExpect(jsonPath("$[0].progressStatus")
                        .value("IN_PROGRESS"));
    }

    @Test
    void dashboardHandlesInternshipWithoutRequiredHours()
            throws Exception {

        Fixture fixture = createFixture(
                "not-configured",
                null
        );


        MockMvc mvc = mockMvc();
        MockHttpSession adminSession = loginAndGetSession(mvc, fixture.admin());

        mvc.perform(
                        get(DASHBOARD_URL)
                                .session(adminSession)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].progressStatus")
                        .value("NOT_CONFIGURED"))
                .andExpect(jsonPath("$[0].remainingHours")
                        .doesNotExist())
                .andExpect(jsonPath("$[0].completionPercentage")
                        .doesNotExist());
    }

    @Test
    void dashboardDoesNotExposeOtherOrganisationsInternships()
            throws Exception {

        Fixture companyA = createFixture(
                "company-a",
                new BigDecimal("100.00")
        );

        Fixture companyB = createFixture(
                "company-b",
                new BigDecimal("100.00")
        );


        MockMvc mvc = mockMvc();
        MockHttpSession adminSession = loginAndGetSession(mvc, companyA.admin());

        mvc.perform(
                        get(DASHBOARD_URL)
                                .session(adminSession)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.internshipId == "
                        + companyA.internship().getId()
                        + ")]").exists())
                .andExpect(jsonPath("$[?(@.internshipId == "
                        + companyB.internship().getId()
                        + ")]").doesNotExist());
    }

    @Test
    void internCannotViewDashboard()
            throws Exception {

        Fixture fixture = createFixture(
                "intern-denied",
                new BigDecimal("100.00")
        );


        MockMvc mvc = mockMvc();
        MockHttpSession internSession = loginAndGetSession(mvc, fixture.intern());

        mvc.perform(
                        get(DASHBOARD_URL)
                                .session(internSession)
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void supervisorCannotViewDashboard()
            throws Exception {

        Fixture fixture = createFixture(
                "supervisor-denied",
                new BigDecimal("100.00")
        );


        MockMvc mvc = mockMvc();
        MockHttpSession supervisorSession = loginAndGetSession(mvc, fixture.supervisor());

        mvc.perform(
                        get(DASHBOARD_URL)
                                .session(supervisorSession)
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedUserCannotViewDashboard()
            throws Exception {

        mockMvc().perform(
                        get(DASHBOARD_URL)
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    void disabledAdminCannotViewDashboard()
            throws Exception {

        Fixture fixture = createFixture(
                "disabled-admin",
                new BigDecimal("100.00")
        );

        fixture.admin().setEnabled(false);
        userRepository.saveAndFlush(fixture.admin());

        String loginBody = """
                {
                  "email": "%s",
                  "password": "%s"
                }
                """.formatted(fixture.admin().getEmail(), PASSWORD);

        MockMvc mvc = mockMvc();
        mvc.perform(
                        post("/api/auth/login")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(loginBody)
                )
                .andExpect(status().isUnauthorized());
    }
}
