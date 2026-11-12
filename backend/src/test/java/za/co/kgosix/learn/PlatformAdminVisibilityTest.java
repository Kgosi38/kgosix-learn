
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
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
    void platformAdminCanViewInternshipsAcrossOrganisations()
            throws Exception {

        String suffix = UUID.randomUUID().toString();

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

        // Verify the platform administrator can see both
        // internships, even when other records exist.

        mockMvc()
                .perform(
                        get("/api/internships/mine")
                                .with(httpBasic(
                                        platformAdmin.getEmail(),
                                        PASSWORD
                                ))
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
