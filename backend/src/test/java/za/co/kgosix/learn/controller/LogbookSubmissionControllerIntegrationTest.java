
package za.co.kgosix.learn.controller;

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

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class LogbookSubmissionControllerIntegrationTest {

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
            LogbookEntry entry
    ) {
    }

    private Fixture createFixture(String label) {

        String unique = label + "-" + UUID.randomUUID();

        Organisation organisation = new Organisation();
        organisation.setName("Submission API Test " + label);
        organisation.setContactEmail(
                "submit-org-" + unique + "@example.test"
        );

        organisation = organisationRepository.saveAndFlush(
                organisation
        );

        User intern = userRepository.saveAndFlush(
                new User(
                        organisation.getId(),
                        "Test Intern",
                        "submit-intern-" + unique + "@example.test",
                        passwordEncoder.encode(PASSWORD),
                        UserRole.INTERN
                )
        );

        User supervisor = userRepository.saveAndFlush(
                new User(
                        organisation.getId(),
                        "Test Supervisor",
                        "submit-supervisor-" + unique + "@example.test",
                        passwordEncoder.encode(PASSWORD),
                        UserRole.SUPERVISOR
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

        LogbookEntry entry = logbookEntryRepository.saveAndFlush(
                new LogbookEntry(
                        internship.getId(),
                        LocalDate.now().minusDays(1),
                        "Developed and tested REST API endpoints",
                        new BigDecimal("7.50")
                )
        );

        return new Fixture(intern, supervisor, entry);
    }

    private String endpoint(Long entryId) {
        return "/api/logbook-entries/" + entryId + "/submit";
    }

    @Test
    void internCanSubmitOwnDraftEntry() throws Exception {

        Fixture fixture = createFixture("success");

        mockMvc().perform(
                        post(endpoint(fixture.entry().getId()))
                                .with(httpBasic(
                                        fixture.intern().getEmail(),
                                        PASSWORD
                                ))
                                .with(csrf())
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(fixture.entry().getId()))
                .andExpect(jsonPath("$.status")
                        .value("SUBMITTED"));
    }

    @Test
    void unauthenticatedSubmissionIsRejected() throws Exception {

        Fixture fixture = createFixture("unauthenticated");

        mockMvc().perform(
                        post(endpoint(fixture.entry().getId()))
                                .with(csrf())
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    void supervisorCannotSubmitLogbookEntry() throws Exception {

        Fixture fixture = createFixture("supervisor");

        mockMvc().perform(
                        post(endpoint(fixture.entry().getId()))
                                .with(httpBasic(
                                        fixture.supervisor().getEmail(),
                                        PASSWORD
                                ))
                                .with(csrf())
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void internCannotSubmitAnotherInternsEntry() throws Exception {

        Fixture fixtureA = createFixture("intern-a");
        Fixture fixtureB = createFixture("intern-b");

        mockMvc().perform(
                        post(endpoint(fixtureB.entry().getId()))
                                .with(httpBasic(
                                        fixtureA.intern().getEmail(),
                                        PASSWORD
                                ))
                                .with(csrf())
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void submissionWithoutCsrfTokenIsRejected() throws Exception {

        Fixture fixture = createFixture("csrf");

        mockMvc().perform(
                        post(endpoint(fixture.entry().getId()))
                                .with(httpBasic(
                                        fixture.intern().getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void cannotSubmitSameEntryTwice() throws Exception {

        Fixture fixture = createFixture("duplicate");

        mockMvc().perform(
                        post(endpoint(fixture.entry().getId()))
                                .with(httpBasic(
                                        fixture.intern().getEmail(),
                                        PASSWORD
                                ))
                                .with(csrf())
                )
                .andExpect(status().isOk());

        mockMvc().perform(
                        post(endpoint(fixture.entry().getId()))
                                .with(httpBasic(
                                        fixture.intern().getEmail(),
                                        PASSWORD
                                ))
                                .with(csrf())
                )
                .andExpect(status().isConflict());
    }
}
