
package za.co.kgosix.learn;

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

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class InternshipRequiredHoursIntegrationTest {

    private static final String PASSWORD = "TestPassword123!";

    private static final String LOGIN_URL = "/api/auth/login";
    private static final String INTERNSHIPS_URL = "/api/internships";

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

    // =========================================================
    // TEST FIXTURES
    // =========================================================

    private record Fixture(
            Organisation organisation,
            User admin,
            User intern,
            User supervisor
    ) {}

    private Fixture createFixture() {

        String suffix = UUID.randomUUID().toString();

        Organisation organisation = new Organisation();
        organisation.setName("Required Hours Test " + suffix);
        organisation.setContactEmail(
                "hours-" + suffix + "@example.test"
        );

        organisation = organisationRepository.saveAndFlush(
                organisation
        );

        User admin = createUser(
                organisation.getId(),
                "Hours Admin",
                "admin-" + suffix + "@example.test",
                UserRole.ADMIN
        );

        User intern = createUser(
                organisation.getId(),
                "Hours Intern",
                "intern-" + suffix + "@example.test",
                UserRole.INTERN
        );

        User supervisor = createUser(
                organisation.getId(),
                "Hours Supervisor",
                "supervisor-" + suffix + "@example.test",
                UserRole.SUPERVISOR
        );

        return new Fixture(
                organisation,
                admin,
                intern,
                supervisor
        );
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
                """.formatted(user.getEmail(), PASSWORD);

        MvcResult result = mvc.perform(
                        post(LOGIN_URL)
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
    // REQUEST BODY
    // =========================================================

    private String requestBody(
            Fixture fixture,
            String requiredHoursJson
    ) {

        String optionalHours = requiredHoursJson == null
                ? ""
                : ", \"requiredHours\": " + requiredHoursJson;

        return """
                {
                  "organisationId": %d,
                  "internId": %d,
                  "supervisorId": %d,
                  "title": "Software Development Internship",
                  "startDate": "2026-11-11",
                  "endDate": "2027-11-11"
                  %s
                }
                """.formatted(
                fixture.organisation().getId(),
                fixture.intern().getId(),
                fixture.supervisor().getId(),
                optionalHours
        );
    }

    // =========================================================
    // VALID HOURS TARGET
    // =========================================================

    @Test
    void adminCanCreateInternshipWithRequiredHours()
            throws Exception {

        Fixture fixture = createFixture();

        MockMvc mvc = mockMvc();

        MockHttpSession adminSession = loginAndGetSession(
                mvc,
                fixture.admin()
        );

        mvc.perform(
                        post(INTERNSHIPS_URL)
                                .session(adminSession)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody(fixture, "960.00"))
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.requiredHours").value(960.0));

        var internships = internshipRepository
                .findByOrganisationId(
                        fixture.organisation().getId()
                );

        assertEquals(1, internships.size());

        Internship saved = internships.get(0);

        assertEquals(
                0,
                new BigDecimal("960.00").compareTo(
                        saved.getRequiredHours()
                )
        );
    }

    // =========================================================
    // OPTIONAL HOURS TARGET
    // =========================================================

    @Test
    void adminCanCreateInternshipWithoutRequiredHours()
            throws Exception {

        Fixture fixture = createFixture();

        MockMvc mvc = mockMvc();

        MockHttpSession adminSession = loginAndGetSession(
                mvc,
                fixture.admin()
        );

        mvc.perform(
                        post(INTERNSHIPS_URL)
                                .session(adminSession)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody(fixture, null))
                )
                .andExpect(status().isCreated());

        var internships = internshipRepository
                .findByOrganisationId(
                        fixture.organisation().getId()
                );

        assertEquals(1, internships.size());
        assertNull(internships.get(0).getRequiredHours());
    }

    // =========================================================
    // INVALID HOURS TARGETS
    // =========================================================

    @Test
    void zeroRequiredHoursIsRejected() throws Exception {
        assertInvalidHours("0");
    }

    @Test
    void negativeRequiredHoursIsRejected() throws Exception {
        assertInvalidHours("-100");
    }

    @Test
    void tooManyDecimalPlacesIsRejected() throws Exception {
        assertInvalidHours("480.555");
    }

    @Test
    void oversizedRequiredHoursIsRejected() throws Exception {
        assertInvalidHours("123456789.00");
    }

    private void assertInvalidHours(String hours)
            throws Exception {

        Fixture fixture = createFixture();

        MockMvc mvc = mockMvc();

        MockHttpSession adminSession = loginAndGetSession(
                mvc,
                fixture.admin()
        );

        mvc.perform(
                        post(INTERNSHIPS_URL)
                                .session(adminSession)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody(fixture, hours))
                )
                .andExpect(status().isBadRequest());

        assertTrue(
                internshipRepository.findByOrganisationId(
                        fixture.organisation().getId()
                ).isEmpty()
        );
    }

    // =========================================================
    // SECURITY
    // =========================================================

    @Test
    void internCannotCreateInternship() throws Exception {

        Fixture fixture = createFixture();

        MockMvc mvc = mockMvc();

        MockHttpSession internSession = loginAndGetSession(
                mvc,
                fixture.intern()
        );

        mvc.perform(
                        post(INTERNSHIPS_URL)
                                .session(internSession)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody(fixture, "960.00"))
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCannotCreateForAnotherOrganisation()
            throws Exception {

        Fixture owner = createFixture();
        Fixture outsider = createFixture();

        MockMvc mvc = mockMvc();

        MockHttpSession outsiderSession = loginAndGetSession(
                mvc,
                outsider.admin()
        );

        mvc.perform(
                        post(INTERNSHIPS_URL)
                                .session(outsiderSession)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody(owner, "960.00"))
                )
                .andExpect(status().isForbidden());

        assertTrue(
                internshipRepository.findByOrganisationId(
                        owner.organisation().getId()
                ).isEmpty()
        );
    }
}
