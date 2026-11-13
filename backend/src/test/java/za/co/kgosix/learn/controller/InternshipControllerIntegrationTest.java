
package za.co.kgosix.learn.controller;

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

import java.time.LocalDate;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class InternshipControllerIntegrationTest {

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

    private record Fixture(
            Organisation organisation,
            User admin,
            User intern,
            User supervisor,
            Internship internship
    ) {
    }

    private Fixture createFixture(String suffix) {

        String unique = suffix + "-" + UUID.randomUUID();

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

    @Test
    void adminCanCreateInternshipForOwnOrganisation()
            throws Exception {

        Fixture fixture = createFixture("own-org");

        mockMvc().perform(
                        post("/api/internships")
                                .with(httpBasic(
                                        fixture.admin().getEmail(),
                                        PASSWORD
                                ))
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

    @Test
    void adminCannotCreateInternshipForAnotherOrganisation()
            throws Exception {

        Fixture fixtureA = createFixture("company-a");
        Fixture fixtureB = createFixture("company-b");

        mockMvc().perform(
                        post("/api/internships")
                                .with(httpBasic(
                                        fixtureA.admin().getEmail(),
                                        PASSWORD
                                ))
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

    @Test
    void adminCannotAssignInternFromAnotherOrganisation()
            throws Exception {

        Fixture fixtureA = createFixture("assign-a");
        Fixture fixtureB = createFixture("assign-b");

        mockMvc().perform(
                        post("/api/internships")
                                .with(httpBasic(
                                        fixtureA.admin().getEmail(),
                                        PASSWORD
                                ))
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

    @Test
    void adminCannotAssignSupervisorFromAnotherOrganisation()
            throws Exception {

        Fixture fixtureA = createFixture("supervisor-a");
        Fixture fixtureB = createFixture("supervisor-b");

        mockMvc().perform(
                        post("/api/internships")
                                .with(httpBasic(
                                        fixtureA.admin().getEmail(),
                                        PASSWORD
                                ))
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

    @Test
    void adminOnlySeesOwnOrganisationInternships()
            throws Exception {

        Fixture fixtureA = createFixture("view-a");
        Fixture fixtureB = createFixture("view-b");

        mockMvc().perform(
                        get("/api/internships/mine")
                                .with(httpBasic(
                                        fixtureA.admin().getEmail(),
                                        PASSWORD
                                ))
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

    @Test
    void internOnlySeesAssignedInternships()
            throws Exception {

        Fixture fixtureA = createFixture("intern-view-a");
        Fixture fixtureB = createFixture("intern-view-b");

        mockMvc().perform(
                        get("/api/internships/mine")
                                .with(httpBasic(
                                        fixtureA.intern().getEmail(),
                                        PASSWORD
                                ))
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

    @Test
    void supervisorOnlySeesAssignedInternships()
            throws Exception {

        Fixture fixtureA = createFixture("supervisor-view-a");
        Fixture fixtureB = createFixture("supervisor-view-b");

        mockMvc().perform(
                        get("/api/internships/mine")
                                .with(httpBasic(
                                        fixtureA.supervisor().getEmail(),
                                        PASSWORD
                                ))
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

    @Test
    void disabledAdminCannotCreateInternship()
            throws Exception {

        Fixture fixture = createFixture("disabled-admin");

        fixture.admin().setEnabled(false);
        userRepository.saveAndFlush(fixture.admin());

        mockMvc().perform(
                        post("/api/internships")
                                .with(httpBasic(
                                        fixture.admin().getEmail(),
                                        PASSWORD
                                ))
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

    @Test
    void unauthenticatedUserCannotCreateInternship()
            throws Exception {

        Fixture fixture = createFixture("unauthenticated");

        mockMvc().perform(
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

    @Test
    void internCannotCreateInternship()
            throws Exception {

        Fixture fixture = createFixture("intern-create");

        mockMvc().perform(
                        post("/api/internships")
                                .with(httpBasic(
                                        fixture.intern().getEmail(),
                                        PASSWORD
                                ))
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
