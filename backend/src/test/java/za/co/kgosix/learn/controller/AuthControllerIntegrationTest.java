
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

import za.co.kgosix.learn.entity.Organisation;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.repository.OrganisationRepository;
import za.co.kgosix.learn.repository.UserRepository;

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
class AuthControllerIntegrationTest {

    private static final String PASSWORD = "TestPassword123!";
    private static final String AUTH_URL = "/api/auth/me";
    private static final String LOGIN_URL = "/api/auth/login";
    private static final String LOGOUT_URL = "/api/auth/logout";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OrganisationRepository organisationRepository;

    @Autowired
    private UserRepository userRepository;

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
            User user
    ) {
    }

    // =========================================================
    // TEST DATA
    // =========================================================

    private Fixture createFixture(UserRole role) {

        Fixture fixture = transactionTemplate().execute(status -> {

            String suffix = UUID.randomUUID().toString();

            Organisation organisation = new Organisation();
            organisation.setName("Auth API Test " + suffix);
            organisation.setContactEmail(
                    "auth-org-" + suffix + "@example.test"
            );

            organisation = organisationRepository.saveAndFlush(
                    organisation
            );

            organisationIds.add(organisation.getId());

            User user = userRepository.saveAndFlush(
                    new User(
                            organisation.getId(),
                            "Authentication Test User",
                            "auth-user-" + suffix + "@example.test",
                            passwordEncoder.encode(PASSWORD),
                            role
                    )
            );

            return new Fixture(organisation, user);
        });

        assertNotNull(fixture);
        return fixture;
    }

    private String loginJson(String email, String password) {
        return """
                {
                    "email": "%s",
                    "password": "%s"
                }
                """.formatted(email, password);
    }

    private MockHttpSession loginAndGetSession(Fixture fixture)
            throws Exception {

        MvcResult result = mockMvc.perform(
                        post(LOGIN_URL)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(loginJson(
                                        fixture.user().getEmail(),
                                        PASSWORD
                                ))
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

    // =========================================================
    // SESSION-BASED PROFILE TESTS
    // =========================================================

    @Test
    void validCredentialsReturnCurrentUser() throws Exception {

        Fixture fixture = createFixture(UserRole.INTERN);
        MockHttpSession session = loginAndGetSession(fixture);

        mockMvc.perform(
                        get(AUTH_URL)
                                .session(session)
                )
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.id").value(
                        fixture.user().getId()
                ))
                .andExpect(jsonPath("$.organisationId").value(
                        fixture.organisation().getId()
                ))
                .andExpect(jsonPath("$.fullName").value(
                        "Authentication Test User"
                ))
                .andExpect(jsonPath("$.email").value(
                        fixture.user().getEmail()
                ))
                .andExpect(jsonPath("$.role").value("INTERN"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void administratorCanRetrieveOwnProfile() throws Exception {

        Fixture fixture = createFixture(UserRole.ADMIN);
        MockHttpSession session = loginAndGetSession(fixture);

        mockMvc.perform(
                        get(AUTH_URL)
                                .session(session)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.organisationId").value(
                        fixture.organisation().getId()
                ));
    }

    @Test
    void incorrectPasswordIsRejected() throws Exception {

        Fixture fixture = createFixture(UserRole.INTERN);

        mockMvc.perform(
                        post(LOGIN_URL)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(loginJson(
                                        fixture.user().getEmail(),
                                        "IncorrectPassword123!"
                                ))
                )
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get(AUTH_URL))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unauthenticatedRequestIsRejected() throws Exception {

        mockMvc.perform(get(AUTH_URL))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void disabledAccountIsRejected() throws Exception {

        Fixture fixture = createFixture(UserRole.INTERN);

        transactionTemplate().executeWithoutResult(status -> {
            User user = userRepository
                    .findById(fixture.user().getId())
                    .orElseThrow();

            user.setEnabled(false);
            userRepository.saveAndFlush(user);
        });

        mockMvc.perform(
                        post(LOGIN_URL)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(loginJson(
                                        fixture.user().getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isUnauthorized());
    }

    // =========================================================
    // SESSION LOGIN TESTS
    // =========================================================

    @Test
    void validLoginCreatesAuthenticatedSession() throws Exception {

        Fixture fixture = createFixture(UserRole.INTERN);
        MockHttpSession session = loginAndGetSession(fixture);

        mockMvc.perform(
                        get(AUTH_URL)
                                .session(session)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(
                        fixture.user().getEmail()
                ))
                .andExpect(jsonPath("$.role").value("INTERN"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void loginReturnsCurrentUserWithoutPasswordHash() throws Exception {

        Fixture fixture = createFixture(UserRole.ADMIN);

        mockMvc.perform(
                        post(LOGIN_URL)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(loginJson(
                                        fixture.user().getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(
                        fixture.user().getEmail()
                ))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void invalidLoginPasswordIsRejected() throws Exception {

        Fixture fixture = createFixture(UserRole.INTERN);

        mockMvc.perform(
                        post(LOGIN_URL)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(loginJson(
                                        fixture.user().getEmail(),
                                        "WrongPassword123!"
                                ))
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    void disabledAccountCannotLogIn() throws Exception {

        Fixture fixture = createFixture(UserRole.INTERN);

        transactionTemplate().executeWithoutResult(status -> {
            User user = userRepository
                    .findById(fixture.user().getId())
                    .orElseThrow();

            user.setEnabled(false);
            userRepository.saveAndFlush(user);
        });

        mockMvc.perform(
                        post(LOGIN_URL)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(loginJson(
                                        fixture.user().getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginWithoutCsrfTokenIsForbidden() throws Exception {

        Fixture fixture = createFixture(UserRole.INTERN);

        mockMvc.perform(
                        post(LOGIN_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(loginJson(
                                        fixture.user().getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isForbidden());
    }

    // =========================================================
    // SESSION LOGOUT TESTS
    // =========================================================

    @Test
    void logoutInvalidatesAuthenticatedSession() throws Exception {

        Fixture fixture = createFixture(UserRole.INTERN);
        MockHttpSession session = loginAndGetSession(fixture);

        mockMvc.perform(
                        get(AUTH_URL)
                                .session(session)
                )
                .andExpect(status().isOk());

        mockMvc.perform(
                        post(LOGOUT_URL)
                                .session(session)
                                .with(csrf())
                )
                .andExpect(status().isNoContent());

        assertTrue(
                session.isInvalid(),
                "Logout must invalidate the authenticated session"
        );

        mockMvc.perform(get(AUTH_URL))
                .andExpect(status().isUnauthorized());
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
