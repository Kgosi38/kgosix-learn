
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

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class LogbookSupervisorReviewControllerIntegrationTest {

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
            User otherSupervisor,
            LogbookEntry entry
    ) {
    }

    private Fixture createFixture(String label) {

        String suffix = label + "-" + UUID.randomUUID();

        Organisation organisation = new Organisation();
        organisation.setName("Review API " + label);
        organisation.setContactEmail(
                "review-org-" + suffix + "@example.test"
        );
        organisation = organisationRepository.saveAndFlush(
                organisation
        );

        User intern = createUser(
                organisation.getId(),
                "Intern",
                UserRole.INTERN,
                suffix
        );

        User supervisor = createUser(
                organisation.getId(),
                "Assigned Supervisor",
                UserRole.SUPERVISOR,
                suffix
        );

        User otherSupervisor = createUser(
                organisation.getId(),
                "Unassigned Supervisor",
                UserRole.SUPERVISOR,
                suffix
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

        LogbookEntry entry = new LogbookEntry(
                internship.getId(),
                LocalDate.now().minusDays(1),
                "Developed and tested REST endpoints",
                new BigDecimal("7.50")
        );

        entry.submit();

        entry = logbookEntryRepository.saveAndFlush(entry);

        return new Fixture(
                intern,
                supervisor,
                otherSupervisor,
                entry
        );
    }

    private User createUser(
            Long organisationId,
            String name,
            UserRole role,
            String suffix
    ) {

        return userRepository.saveAndFlush(
                new User(
                        organisationId,
                        name,
                        name.toLowerCase().replace(" ", "-")
                                + "-" + UUID.randomUUID()
                                + "-" + suffix + "@example.test",
                        passwordEncoder.encode(PASSWORD),
                        role
                )
        );
    }

    private String approveUrl(Long entryId) {
        return "/api/logbook-entries/" + entryId + "/approve";
    }

    private String rejectUrl(Long entryId) {
        return "/api/logbook-entries/" + entryId + "/reject";
    }

    @Test
    void assignedSupervisorCanApproveEntry() throws Exception {

        Fixture fixture = createFixture("approve");

        mockMvc().perform(
                        post(approveUrl(fixture.entry().getId()))
                                .with(httpBasic(
                                        fixture.supervisor().getEmail(),
                                        PASSWORD
                                ))
                                .with(csrf())
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.reviewedAt").isNotEmpty());
    }

    @Test
    void assignedSupervisorCanRejectWithFeedback() throws Exception {

        Fixture fixture = createFixture("reject");

        mockMvc().perform(
                        post(rejectUrl(fixture.entry().getId()))
                                .with(httpBasic(
                                        fixture.supervisor().getEmail(),
                                        PASSWORD
                                ))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                  "feedback": "Please add more details."
                                }
                                """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.supervisorFeedback")
                        .value("Please add more details."));
    }

    @Test
    void internCannotApproveEntry() throws Exception {

        Fixture fixture = createFixture("intern-approve");

        mockMvc().perform(
                        post(approveUrl(fixture.entry().getId()))
                                .with(httpBasic(
                                        fixture.intern().getEmail(),
                                        PASSWORD
                                ))
                                .with(csrf())
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void internCannotRejectEntry() throws Exception {

        Fixture fixture = createFixture("intern-reject");

        mockMvc().perform(
                        post(rejectUrl(fixture.entry().getId()))
                                .with(httpBasic(
                                        fixture.intern().getEmail(),
                                        PASSWORD
                                ))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                  "feedback": "Not authorised"
                                }
                                """)
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void unassignedSupervisorCannotApproveEntry() throws Exception {

        Fixture fixture = createFixture("unassigned");

        mockMvc().perform(
                        post(approveUrl(fixture.entry().getId()))
                                .with(httpBasic(
                                        fixture.otherSupervisor().getEmail(),
                                        PASSWORD
                                ))
                                .with(csrf())
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void crossOrganisationSupervisorCannotRejectEntry()
            throws Exception {

        Fixture fixtureA = createFixture("organisation-a");
        Fixture fixtureB = createFixture("organisation-b");

        mockMvc().perform(
                        post(rejectUrl(fixtureB.entry().getId()))
                                .with(httpBasic(
                                        fixtureA.supervisor().getEmail(),
                                        PASSWORD
                                ))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                  "feedback": "Not authorised"
                                }
                                """)
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void approvalWithoutCsrfIsRejected() throws Exception {

        Fixture fixture = createFixture("csrf");

        mockMvc().perform(
                        post(approveUrl(fixture.entry().getId()))
                                .with(httpBasic(
                                        fixture.supervisor().getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void rejectionWithoutFeedbackIsRejected() throws Exception {

        Fixture fixture = createFixture("feedback");

        mockMvc().perform(
                        post(rejectUrl(fixture.entry().getId()))
                                .with(httpBasic(
                                        fixture.supervisor().getEmail(),
                                        PASSWORD
                                ))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                  "feedback": ""
                                }
                                """)
                )
                .andExpect(status().isBadRequest());
    }

    @Test
    void cannotApproveEntryTwice() throws Exception {

        Fixture fixture = createFixture("duplicate");

        mockMvc().perform(
                        post(approveUrl(fixture.entry().getId()))
                                .with(httpBasic(
                                        fixture.supervisor().getEmail(),
                                        PASSWORD
                                ))
                                .with(csrf())
                )
                .andExpect(status().isOk());

        mockMvc().perform(
                        post(approveUrl(fixture.entry().getId()))
                                .with(httpBasic(
                                        fixture.supervisor().getEmail(),
                                        PASSWORD
                                ))
                                .with(csrf())
                )
                .andExpect(status().isConflict());
    }

    @Test
    void unauthenticatedApprovalIsRejected() throws Exception {

        Fixture fixture = createFixture("unauthenticated");

        mockMvc().perform(
                        post(approveUrl(fixture.entry().getId()))
                                .with(csrf())
                )
                .andExpect(status().isUnauthorized());
    }
}
