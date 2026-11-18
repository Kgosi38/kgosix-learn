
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

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PlatformAdminVisibilityTest {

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

    // =========================================================
    // TEST DATA HELPERS
    // =========================================================

    private Organisation createOrganisation(
            String name,
            String email
    ) {

        Organisation organisation = new Organisation();
        organisation.setName(name);
        organisation.setContactEmail(email);

        return organisationRepository.saveAndFlush(organisation);
    }

    private User createUser(
            Long organisationId,
            String name,
            String email,
            UserRole role
    ) {

        User user = new User(
                organisationId,
                name,
                email,
                passwordEncoder.encode(PASSWORD),
                role
        );

        return userRepository.saveAndFlush(user);
    }

    private Internship createInternship(
            Long organisationId,
            Long internId,
            Long supervisorId,
            String title
    ) {

        Internship internship = new Internship(
                organisationId,
                internId,
                supervisorId,
                title,
                LocalDate.of(2026, 11, 11),
                LocalDate.of(2027, 11, 11)
        );

        return internshipRepository.saveAndFlush(internship);
    }

    // =========================================================
    // SESSION AUTHENTICATION HELPER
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
    // PLATFORM ADMIN VISIBILITY TEST
    // =========================================================

    @Test
    void platformAdminCanViewInternshipsAcrossOrganisations()
            throws Exception {

        // Short UUID prevents overly long login emails.
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        // Create platform administrator.

        User platformAdmin = createUser(
                null,
                "Platform Administrator",
                "platform-visibility-" + suffix + "@example.test",
                UserRole.PLATFORM_ADMIN
        );

        // Create two separate organisations.

        Organisation organisationA = createOrganisation(
                "Platform Visibility Organisation A",
                "platform-org-a-" + suffix + "@example.test"
        );

        Organisation organisationB = createOrganisation(
                "Platform Visibility Organisation B",
                "platform-org-b-" + suffix + "@example.test"
        );

        // Create users for Organisation A.

        User internA = createUser(
                organisationA.getId(),
                "Intern A",
                "platform-intern-a-" + suffix + "@example.test",
                UserRole.INTERN
        );

        User supervisorA = createUser(
                organisationA.getId(),
                "Supervisor A",
                "platform-supervisor-a-" + suffix + "@example.test",
                UserRole.SUPERVISOR
        );

        // Create users for Organisation B.

        User internB = createUser(
                organisationB.getId(),
                "Intern B",
                "platform-intern-b-" + suffix + "@example.test",
                UserRole.INTERN
        );

        User supervisorB = createUser(
                organisationB.getId(),
                "Supervisor B",
                "platform-supervisor-b-" + suffix + "@example.test",
                UserRole.SUPERVISOR
        );

        // Create an internship in each organisation.

        Internship internshipA = createInternship(
                organisationA.getId(),
                internA.getId(),
                supervisorA.getId(),
                "Organisation A Internship"
        );

        Internship internshipB = createInternship(
                organisationB.getId(),
                internB.getId(),
                supervisorB.getId(),
                "Organisation B Internship"
        );

        // Log in through the real authentication endpoint.

        MockMvc mvc = mockMvc();

        MockHttpSession platformAdminSession =
                loginAndGetSession(mvc, platformAdmin);

        // Verify the platform administrator can see
        // internships belonging to both organisations.

        mvc.perform(
                        get("/api/internships/mine")
                                .session(platformAdminSession)
                )
                .andExpect(status().isOk())

                .andExpect(
                        jsonPath(
                                "$[?(@.id == "
                                        + internshipA.getId()
                                        + ")]"
                        ).isNotEmpty()
                )

                .andExpect(
                        jsonPath(
                                "$[?(@.id == "
                                        + internshipB.getId()
                                        + ")]"
                        ).isNotEmpty()
                )

                .andExpect(
                        jsonPath(
                                "$[?(@.organisationId == "
                                        + organisationA.getId()
                                        + ")]"
                        ).isNotEmpty()
                )

                .andExpect(
                        jsonPath(
                                "$[?(@.organisationId == "
                                        + organisationB.getId()
                                        + ")]"
                        ).isNotEmpty()
                );
    }
}
