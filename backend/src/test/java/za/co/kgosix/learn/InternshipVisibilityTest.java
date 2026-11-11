
package za.co.kgosix.learn;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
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

import java.time.LocalDate;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class InternshipVisibilityTest {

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

    @Test
    void organisationAdminSeesOnlyOwnOrganisationInternships()
            throws Exception {

        Organisation orgA = createOrganisation(
                "Visibility Organisation A",
                "visibility-a@example.test"
        );

        Organisation orgB = createOrganisation(
                "Visibility Organisation B",
                "visibility-b@example.test"
        );

        User adminA = createUser(
                orgA.getId(),
                "Admin A",
                "visibility-admin-a@example.test",
                UserRole.ADMIN
        );

        User internA = createUser(
                orgA.getId(),
                "Intern A",
                "visibility-intern-a@example.test",
                UserRole.INTERN
        );

        User supervisorA = createUser(
                orgA.getId(),
                "Supervisor A",
                "visibility-supervisor-a@example.test",
                UserRole.SUPERVISOR
        );

        User internB = createUser(
                orgB.getId(),
                "Intern B",
                "visibility-intern-b@example.test",
                UserRole.INTERN
        );

        User supervisorB = createUser(
                orgB.getId(),
                "Supervisor B",
                "visibility-supervisor-b@example.test",
                UserRole.SUPERVISOR
        );

        createInternship(
                orgA.getId(),
                internA.getId(),
                supervisorA.getId(),
                "Organisation A Internship"
        );

        createInternship(
                orgB.getId(),
                internB.getId(),
                supervisorB.getId(),
                "Organisation B Internship"
        );

        mockMvc()
                .perform(get("/api/internships/mine")
                        .with(httpBasic(
                                adminA.getEmail(),
                                PASSWORD
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].organisationId")
                        .value(orgA.getId()))
                .andExpect(jsonPath("$[0].title")
                        .value("Organisation A Internship"));
    }

    @Test
    void supervisorSeesOnlyAssignedInternships()
            throws Exception {

        Organisation organisation = createOrganisation(
                "Supervisor Visibility Organisation",
                "supervisor-visibility@example.test"
        );

        User supervisorA = createUser(
                organisation.getId(),
                "Supervisor A",
                "assigned-supervisor-a@example.test",
                UserRole.SUPERVISOR
        );

        User supervisorB = createUser(
                organisation.getId(),
                "Supervisor B",
                "assigned-supervisor-b@example.test",
                UserRole.SUPERVISOR
        );

        User internA = createUser(
                organisation.getId(),
                "Intern A",
                "assigned-intern-a@example.test",
                UserRole.INTERN
        );

        User internB = createUser(
                organisation.getId(),
                "Intern B",
                "assigned-intern-b@example.test",
                UserRole.INTERN
        );

        createInternship(
                organisation.getId(),
                internA.getId(),
                supervisorA.getId(),
                "Supervisor A Internship"
        );

        createInternship(
                organisation.getId(),
                internB.getId(),
                supervisorB.getId(),
                "Supervisor B Internship"
        );

        mockMvc()
                .perform(get("/api/internships/mine")
                        .with(httpBasic(
                                supervisorA.getEmail(),
                                PASSWORD
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].supervisorId")
                        .value(supervisorA.getId()))
                .andExpect(jsonPath("$[0].title")
                        .value("Supervisor A Internship"));
    }

    @Test
    void internSeesOnlyTheirOwnInternships()
            throws Exception {

        Organisation organisation = createOrganisation(
                "Intern Visibility Organisation",
                "intern-visibility@example.test"
        );

        User internA = createUser(
                organisation.getId(),
                "Intern A",
                "own-intern-a@example.test",
                UserRole.INTERN
        );

        User internB = createUser(
                organisation.getId(),
                "Intern B",
                "own-intern-b@example.test",
                UserRole.INTERN
        );

        User supervisor = createUser(
                organisation.getId(),
                "Supervisor",
                "own-supervisor@example.test",
                UserRole.SUPERVISOR
        );

        createInternship(
                organisation.getId(),
                internA.getId(),
                supervisor.getId(),
                "Intern A Internship"
        );

        createInternship(
                organisation.getId(),
                internB.getId(),
                supervisor.getId(),
                "Intern B Internship"
        );

        mockMvc()
                .perform(get("/api/internships/mine")
                        .with(httpBasic(
                                internA.getEmail(),
                                PASSWORD
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].internId")
                        .value(internA.getId()))
                .andExpect(jsonPath("$[0].title")
                        .value("Intern A Internship"));
    }
}
