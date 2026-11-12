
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

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class LogbookVisibilityIntegrationTest {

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
    private LogbookEntryRepository logbookEntryRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private MockMvc mockMvc() {
        return MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    private record Fixture(
            User intern,
            User supervisor,
            User admin,
            Internship internship
    ) {
    }

    private Fixture createFixture(String label) {

        String unique = label + "-" + UUID.randomUUID();

        Organisation organisation = new Organisation();
        organisation.setName("Visibility Test " + label);
        organisation.setContactEmail(
                "visibility-org-" + unique + "@example.test"
        );

        organisation = organisationRepository.saveAndFlush(
                organisation
        );

        User intern = userRepository.saveAndFlush(
                new User(
                        organisation.getId(),
                        "Test Intern",
                        "visibility-intern-" + unique + "@example.test",
                        passwordEncoder.encode(PASSWORD),
                        UserRole.INTERN
                )
        );

        User supervisor = userRepository.saveAndFlush(
                new User(
                        organisation.getId(),
                        "Test Supervisor",
                        "visibility-supervisor-" + unique + "@example.test",
                        passwordEncoder.encode(PASSWORD),
                        UserRole.SUPERVISOR
                )
        );

        User admin = userRepository.saveAndFlush(
                new User(
                        organisation.getId(),
                        "Test Admin",
                        "visibility-admin-" + unique + "@example.test",
                        passwordEncoder.encode(PASSWORD),
                        UserRole.ADMIN
                )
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

    private String endpoint(Long internshipId) {
        return "/api/logbook-entries/internship/" + internshipId;
    }

    @Test
    void internCanViewOwnLogbook() throws Exception {

        Fixture fixture = createFixture("own");

        mockMvc().perform(
                        get(endpoint(fixture.internship().getId()))
                                .with(httpBasic(
                                        fixture.intern().getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].internshipId")
                        .value(fixture.internship().getId()))
                .andExpect(jsonPath("$[0].status")
                        .value("DRAFT"));
    }

    @Test
    void internCannotViewAnotherInternship() throws Exception {

        Fixture fixtureA = createFixture("intern-a");
        Fixture fixtureB = createFixture("intern-b");

        mockMvc().perform(
                        get(endpoint(fixtureB.internship().getId()))
                                .with(httpBasic(
                                        fixtureA.intern().getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void assignedSupervisorCanViewLogbook() throws Exception {

        Fixture fixture = createFixture("supervisor");

        mockMvc().perform(
                        get(endpoint(fixture.internship().getId()))
                                .with(httpBasic(
                                        fixture.supervisor().getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void unassignedSupervisorCannotViewLogbook() throws Exception {

        Fixture fixtureA = createFixture("supervisor-a");
        Fixture fixtureB = createFixture("supervisor-b");

        mockMvc().perform(
                        get(endpoint(fixtureB.internship().getId()))
                                .with(httpBasic(
                                        fixtureA.supervisor().getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void organisationAdminCanViewOwnOrganisationLogbook()
            throws Exception {

        Fixture fixture = createFixture("admin");

        mockMvc().perform(
                        get(endpoint(fixture.internship().getId()))
                                .with(httpBasic(
                                        fixture.admin().getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void organisationAdminCannotViewOtherOrganisationLogbook()
            throws Exception {

        Fixture fixtureA = createFixture("admin-a");
        Fixture fixtureB = createFixture("admin-b");

        mockMvc().perform(
                        get(endpoint(fixtureB.internship().getId()))
                                .with(httpBasic(
                                        fixtureA.admin().getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isForbidden());
    }
}
