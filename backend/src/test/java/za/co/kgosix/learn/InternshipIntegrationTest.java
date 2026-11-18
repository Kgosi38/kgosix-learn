
package za.co.kgosix.learn;

import jakarta.servlet.http.HttpSession;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.mock.web.MockHttpSession;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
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

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class InternshipIntegrationTest {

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
            String password,
            UserRole role
    ) {
        User user = new User(
                organisationId,
                name,
                email,
                passwordEncoder.encode(password),
                role
        );

        return userRepository.saveAndFlush(user);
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
        assertNotNull(session, "Successful login must create a session");
        assertInstanceOf(MockHttpSession.class, session);
        return (MockHttpSession) session;
    }

    @Test
    void organisationAdminCanCreateInternshipForOwnOrganisation()
            throws Exception {

        Organisation organisation = createOrganisation(
                "Integration Test Organisation",
                "integration@example.test"
        );

        Long organisationId = organisation.getId();

        String adminEmail = "integration-admin@example.test";
        String adminPassword = "TestPassword123!";

        createUser(
                organisationId,
                "Integration Test Admin",
                adminEmail,
                adminPassword,
                UserRole.ADMIN
        );

        User intern = createUser(
                organisationId,
                "Integration Test Intern",
                "integration-intern@example.test",
                "InternPassword123!",
                UserRole.INTERN
        );

        User supervisor = createUser(
                organisationId,
                "Integration Test Supervisor",
                "integration-supervisor@example.test",
                "SupervisorPassword123!",
                UserRole.SUPERVISOR
        );

        String requestBody = """
                {
                  "organisationId": %d,
                  "internId": %d,
                  "supervisorId": %d,
                  "title": "Software Development Internship",
                  "startDate": "2026-11-11",
                  "endDate": "2027-11-11"
                }
                """.formatted(
                organisationId,
                intern.getId(),
                supervisor.getId()
        );

        mockMvc()
                .perform(post("/api/internships")
                        .with(csrf())
                        .session(loginAndGetSession(mockMvc(), adminEmail, adminPassword))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated());

        var internships = internshipRepository
                .findByOrganisationId(organisationId);

        assertEquals(1, internships.size());

        Internship savedInternship = internships.get(0);

        assertEquals(
                organisationId,
                savedInternship.getOrganisationId()
        );

        assertEquals(
                intern.getId(),
                savedInternship.getInternId()
        );

        assertEquals(
                supervisor.getId(),
                savedInternship.getSupervisorId()
        );

        assertEquals(
                "Software Development Internship",
                savedInternship.getTitle()
        );

        assertTrue(savedInternship.getId() != null);
    }

    @Test
    void adminCannotAssignInternFromAnotherOrganisation()
            throws Exception {

        Organisation organisationA = createOrganisation(
                "Cross Tenant Organisation A",
                "cross-a@example.test"
        );

        Organisation organisationB = createOrganisation(
                "Cross Tenant Organisation B",
                "cross-b@example.test"
        );

        String adminEmail = "cross-admin@example.test";
        String adminPassword = "TestPassword123!";

        createUser(
                organisationA.getId(),
                "Cross Tenant Admin",
                adminEmail,
                adminPassword,
                UserRole.ADMIN
        );

        User supervisorA = createUser(
                organisationA.getId(),
                "Supervisor A",
                "cross-supervisor@example.test",
                "SupervisorPassword123!",
                UserRole.SUPERVISOR
        );

        User internB = createUser(
                organisationB.getId(),
                "Intern B",
                "cross-intern@example.test",
                "InternPassword123!",
                UserRole.INTERN
        );

        String requestBody = """
                {
                  "organisationId": %d,
                  "internId": %d,
                  "supervisorId": %d,
                  "title": "Cross Organisation Internship",
                  "startDate": "2026-11-11",
                  "endDate": "2027-11-11"
                }
                """.formatted(
                organisationA.getId(),
                internB.getId(),
                supervisorA.getId()
        );

        mockMvc()
                .perform(post("/api/internships")
                        .with(csrf())
                        .session(loginAndGetSession(mockMvc(), adminEmail, adminPassword))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());

        var internships = internshipRepository
                .findByOrganisationId(organisationA.getId());

        assertTrue(internships.isEmpty());
    }

    @Test
    void adminCannotAssignSupervisorFromAnotherOrganisation()
            throws Exception {

        Organisation organisationA = createOrganisation(
                "Supervisor Isolation Organisation A",
                "supervisor-a@example.test"
        );

        Organisation organisationB = createOrganisation(
                "Supervisor Isolation Organisation B",
                "supervisor-b@example.test"
        );

        String adminEmail = "supervisor-test-admin@example.test";
        String adminPassword = "TestPassword123!";

        createUser(
                organisationA.getId(),
                "Supervisor Test Admin",
                adminEmail,
                adminPassword,
                UserRole.ADMIN
        );

        User internA = createUser(
                organisationA.getId(),
                "Intern A",
                "supervisor-test-intern@example.test",
                "InternPassword123!",
                UserRole.INTERN
        );

        User supervisorB = createUser(
                organisationB.getId(),
                "Supervisor B",
                "supervisor-test-external@example.test",
                "SupervisorPassword123!",
                UserRole.SUPERVISOR
        );

        String requestBody = """
                {
                  "organisationId": %d,
                  "internId": %d,
                  "supervisorId": %d,
                  "title": "Invalid Supervisor Assignment",
                  "startDate": "2026-11-11",
                  "endDate": "2027-11-11"
                }
                """.formatted(
                organisationA.getId(),
                internA.getId(),
                supervisorB.getId()
        );

        mockMvc()
                .perform(post("/api/internships")
                        .with(csrf())
                        .session(loginAndGetSession(mockMvc(), adminEmail, adminPassword))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());

        var internships = internshipRepository
                .findByOrganisationId(organisationA.getId());

        assertTrue(internships.isEmpty());
    }
}
