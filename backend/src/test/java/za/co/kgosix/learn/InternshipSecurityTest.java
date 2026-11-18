
package za.co.kgosix.learn;

import jakarta.servlet.http.HttpSession;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import za.co.kgosix.learn.entity.Organisation;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.repository.OrganisationRepository;
import za.co.kgosix.learn.repository.UserRepository;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class InternshipSecurityTest {

    private static final String TEST_PASSWORD = "TestPassword123!";

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private OrganisationRepository organisationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private MockMvc mockMvc() {
        return MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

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
                "Successful login should create a session"
        );

        assertInstanceOf(MockHttpSession.class, session);

        return (MockHttpSession) session;
    }

    private User createTestUser(UserRole role) {

        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        Organisation organisation = new Organisation();
        organisation.setName("Security Test " + suffix);
        organisation.setContactEmail(
                "security-org-" + suffix + "@example.test"
        );

        organisation = organisationRepository.saveAndFlush(
                organisation
        );

        User user = new User(
                organisation.getId(),
                "Security Test User",
                "security-" + suffix + "@example.test",
                passwordEncoder.encode(TEST_PASSWORD),
                role
        );

        return userRepository.saveAndFlush(user);
    }

    // =========================================================
    // TEST 1: UNAUTHENTICATED USER CANNOT VIEW INTERNSHIPS
    // =========================================================

    @Test
    void unauthenticatedUserCannotViewInternships()
            throws Exception {

        mockMvc()
                .perform(get("/api/internships/mine"))
                .andExpect(status().isUnauthorized());
    }

    // =========================================================
    // TEST 2: INTERN CANNOT CREATE INTERNSHIP
    // =========================================================

    @Test
    @WithMockUser(roles = "INTERN")
    void internCannotCreateInternship()
            throws Exception {

        mockMvc()
                .perform(
                        post("/api/internships")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}")
                )
                .andExpect(status().isForbidden());
    }

    // =========================================================
    // TEST 3: ADMINISTRATOR REQUIRES CSRF
    // =========================================================

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    void administratorCannotCreateInternshipWithoutCsrf()
            throws Exception {

        mockMvc()
                .perform(
                        post("/api/internships")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}")
                )
                .andExpect(status().isForbidden());
    }

    // =========================================================
    // TEST 4: ADMINISTRATOR WITH CSRF REACHES VALIDATION
    // =========================================================

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    void administratorWithCsrfReachesValidation()
            throws Exception {

        mockMvc()
                .perform(
                        post("/api/internships")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}")
                )
                .andExpect(status().isBadRequest());
    }

    // =========================================================
    // TEST 5: ORGANISATION ISOLATION
    // =========================================================

    @Test
    void organisationAdminCannotCreateInternshipForAnotherOrganisation()
            throws Exception {

        Organisation organisationA = new Organisation();
        organisationA.setName("Tenant Isolation Test A");
        organisationA.setContactEmail("tenant-a@example.test");

        organisationA = organisationRepository.saveAndFlush(
                organisationA
        );

        Organisation organisationB = new Organisation();
        organisationB.setName("Tenant Isolation Test B");
        organisationB.setContactEmail("tenant-b@example.test");

        organisationB = organisationRepository.saveAndFlush(
                organisationB
        );

        String adminEmail = "tenant-admin@example.test";

        User adminA = new User(
                organisationA.getId(),
                "Tenant Admin A",
                adminEmail,
                passwordEncoder.encode(TEST_PASSWORD),
                UserRole.ADMIN
        );

        userRepository.saveAndFlush(adminA);

        MockMvc mvc = mockMvc();

        MockHttpSession adminSession = loginAndGetSession(
                mvc,
                adminEmail,
                TEST_PASSWORD
        );

        String requestBody = """
                {
                  "organisationId": %d,
                  "internId": 999999,
                  "supervisorId": 999998,
                  "title": "Unauthorised Internship",
                  "startDate": "2026-11-11",
                  "endDate": "2027-05-11"
                }
                """.formatted(organisationB.getId());

        mvc.perform(
                        post("/api/internships")
                                .session(adminSession)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isForbidden());
    }

    // =========================================================
    // TEST 6: HTTP BASIC AUTHENTICATION IS DISABLED
    // =========================================================

    @Test
    void httpBasicCredentialsCannotAuthenticateProtectedEndpoint()
            throws Exception {

        User user = createTestUser(UserRole.INTERN);

        String credentials = user.getEmail()
                + ":"
                + TEST_PASSWORD;

        String encodedCredentials = Base64.getEncoder()
                .encodeToString(
                        credentials.getBytes(StandardCharsets.UTF_8)
                );

        MockMvc mvc = mockMvc();

        // A valid username/password sent using HTTP Basic
        // must not authenticate the request.

        mvc.perform(
                        get("/api/internships/mine")
                                .header(
                                        "Authorization",
                                        "Basic " + encodedCredentials
                                )
                )
                .andExpect(status().isUnauthorized());

        // The same credentials must work through the
        // supported session-based login endpoint.

        MockHttpSession session = loginAndGetSession(
                mvc,
                user.getEmail(),
                TEST_PASSWORD
        );

        mvc.perform(
                        get("/api/auth/me")
                                .session(session)
                )
                .andExpect(status().isOk());
    }

    // =========================================================
    // TEST 7: LOGOUT INVALIDATES AUTHENTICATED SESSION
    // =========================================================

    @Test
    void logoutInvalidatesSessionAndPreventsFurtherAccess()
            throws Exception {

        User user = createTestUser(UserRole.INTERN);

        MockMvc mvc = mockMvc();

        // Step 1: Login and obtain a real session.

        MockHttpSession session = loginAndGetSession(
                mvc,
                user.getEmail(),
                TEST_PASSWORD
        );

        // Step 2: Verify authenticated access works.

        mvc.perform(
                        get("/api/auth/me")
                                .session(session)
                )
                .andExpect(status().isOk());

        // Step 3: Logout using the authenticated session.
        // CSRF is required because logout uses POST.

        mvc.perform(
                        post("/api/auth/logout")
                                .session(session)
                                .with(csrf())
                )
                .andExpect(status().isNoContent());

        // Step 4: Verify the session was invalidated.

        assertTrue(
                session.isInvalid(),
                "Logout must invalidate the HTTP session"
        );

        // Step 5: Verify requests without a valid
        // session cannot access protected endpoints.

        mvc.perform(
                        get("/api/auth/me")
                )
                .andExpect(status().isUnauthorized());
    }
}
