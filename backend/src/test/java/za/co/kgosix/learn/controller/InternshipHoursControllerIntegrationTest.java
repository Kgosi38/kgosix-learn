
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

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class InternshipHoursControllerIntegrationTest {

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
            Organisation organisation,
            User admin,
            User intern,
            User supervisor,
            Internship internship
    ) {
    }

    private User createUser(
            Long organisationId,
            String name,
            String email,
            UserRole role
    ) {
        return userRepository.saveAndFlush(
                new User(
                        organisationId,
                        name,
                        email,
                        passwordEncoder.encode(PASSWORD),
                        role
                )
        );
    }

    private Fixture createFixture(
            String suffix,
            BigDecimal requiredHours
    ) {
        String unique = suffix + "-" + UUID.randomUUID();

        Organisation organisation = new Organisation();
        organisation.setName("Hours Test " + suffix);
        organisation.setContactEmail(
                "hours-" + unique + "@example.test"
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
                        LocalDate.now().minusDays(60),
                        null,
                        requiredHours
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

    private void createEntry(
            Long internshipId,
            int daysAgo,
            String hours,
            String status
    ) {
        LogbookEntry entry = new LogbookEntry(
                internshipId,
                LocalDate.now().minusDays(daysAgo),
                "Completed software development tasks",
                new BigDecimal(hours)
        );

        switch (status) {
            case "DRAFT" -> {
                // New entries start as drafts.
            }
            case "SUBMITTED" -> entry.submit();
            case "APPROVED" -> {
                entry.submit();
                entry.approve();
            }
            case "REJECTED" -> {
                entry.submit();
                entry.reject("Please correct this entry");
            }
            default -> throw new IllegalArgumentException(
                    "Unknown status: " + status
            );
        }

        logbookEntryRepository.saveAndFlush(entry);
    }

    private void createApprovedEntries(
            Long internshipId,
            int startingDaysAgo,
            int numberOfDays,
            String hoursPerDay
    ) {
        for (int i = 0; i < numberOfDays; i++) {
            createEntry(
                    internshipId,
                    startingDaysAgo - i,
                    hoursPerDay,
                    "APPROVED"
            );
        }
    }

    private String hoursUrl(Long internshipId) {
        return "/api/internships/"
                + internshipId
                + "/hours-summary";
    }

    @Test
    void approvedHoursCountTowardsCompletion()
            throws Exception {

        Fixture fixture = createFixture(
                "approved",
                new BigDecimal("200.00")
        );

        Long internshipId = fixture.internship().getId();

        // 15 separate days, each with 8 approved hours.
        // Total approved hours = 120.
        createApprovedEntries(
                internshipId,
                25,
                15,
                "8.00"
        );

        // Other statuses must not count as approved hours.
        createEntry(internshipId, 9, "8.00", "SUBMITTED");
        createEntry(internshipId, 8, "8.00", "SUBMITTED");
        createEntry(internshipId, 7, "8.00", "DRAFT");
        createEntry(internshipId, 6, "4.00", "REJECTED");

        mockMvc().perform(
                        get(hoursUrl(internshipId))
                                .with(httpBasic(
                                        fixture.admin().getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approvedHours").value(120.0))
                .andExpect(jsonPath("$.pendingHours").value(16.0))
                .andExpect(jsonPath("$.draftHours").value(8.0))
                .andExpect(jsonPath("$.rejectedHours").value(4.0))
                .andExpect(jsonPath("$.remainingHours").value(80.0))
                .andExpect(jsonPath("$.completionPercentage").value(60.0))
                .andExpect(jsonPath("$.progressStatus")
                        .value("IN_PROGRESS"));
    }

    @Test
    void internshipWithoutRequiredHoursIsNotConfigured()
            throws Exception {

        Fixture fixture = createFixture("no-target", null);

        mockMvc().perform(
                        get(hoursUrl(fixture.internship().getId()))
                                .with(httpBasic(
                                        fixture.admin().getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.progressStatus")
                        .value("NOT_CONFIGURED"))
                .andExpect(jsonPath("$.remainingHours").doesNotExist())
                .andExpect(jsonPath("$.completionPercentage").doesNotExist());
    }

    @Test
    void internshipWithNoApprovedHoursIsNotStarted()
            throws Exception {

        Fixture fixture = createFixture(
                "not-started",
                new BigDecimal("100.00")
        );

        createEntry(
                fixture.internship().getId(),
                1,
                "8.00",
                "SUBMITTED"
        );

        mockMvc().perform(
                        get(hoursUrl(fixture.internship().getId()))
                                .with(httpBasic(
                                        fixture.admin().getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approvedHours").value(0.0))
                .andExpect(jsonPath("$.remainingHours").value(100.0))
                .andExpect(jsonPath("$.completionPercentage").value(0.0))
                .andExpect(jsonPath("$.progressStatus")
                        .value("NOT_STARTED"));
    }

    @Test
    void reachingRequiredHoursMarksInternshipCompleted()
            throws Exception {

        Fixture fixture = createFixture(
                "completed",
                new BigDecimal("100.00")
        );

        Long internshipId = fixture.internship().getId();

        // 12 days x 8 hours = 96 hours.
        createApprovedEntries(
                internshipId,
                20,
                12,
                "8.00"
        );

        // One additional day = 4 hours.
        // Total = 100 hours.
        createEntry(
                internshipId,
                8,
                "4.00",
                "APPROVED"
        );

        mockMvc().perform(
                        get(hoursUrl(internshipId))
                                .with(httpBasic(
                                        fixture.admin().getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approvedHours").value(100.0))
                .andExpect(jsonPath("$.remainingHours").value(0.0))
                .andExpect(jsonPath("$.completionPercentage").value(100.0))
                .andExpect(jsonPath("$.progressStatus")
                        .value("COMPLETED"));
    }

    @Test
    void adminCannotViewAnotherOrganisationsHours()
            throws Exception {

        Fixture companyA = createFixture(
                "company-a",
                new BigDecimal("200.00")
        );

        Fixture companyB = createFixture(
                "company-b",
                new BigDecimal("200.00")
        );

        mockMvc().perform(
                        get(hoursUrl(companyB.internship().getId()))
                                .with(httpBasic(
                                        companyA.admin().getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void internCanViewAssignedInternshipHours()
            throws Exception {

        Fixture fixture = createFixture(
                "intern-own",
                new BigDecimal("100.00")
        );

        mockMvc().perform(
                        get(hoursUrl(fixture.internship().getId()))
                                .with(httpBasic(
                                        fixture.intern().getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isOk());
    }

    @Test
    void internCannotViewAnotherInternshipsHours()
            throws Exception {

        Fixture companyA = createFixture(
                "intern-a",
                new BigDecimal("100.00")
        );

        Fixture companyB = createFixture(
                "intern-b",
                new BigDecimal("100.00")
        );

        mockMvc().perform(
                        get(hoursUrl(companyB.internship().getId()))
                                .with(httpBasic(
                                        companyA.intern().getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void supervisorCanViewAssignedInternshipHours()
            throws Exception {

        Fixture fixture = createFixture(
                "supervisor-own",
                new BigDecimal("100.00")
        );

        mockMvc().perform(
                        get(hoursUrl(fixture.internship().getId()))
                                .with(httpBasic(
                                        fixture.supervisor().getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isOk());
    }

    @Test
    void supervisorCannotViewAnotherInternshipsHours()
            throws Exception {

        Fixture companyA = createFixture(
                "supervisor-a",
                new BigDecimal("100.00")
        );

        Fixture companyB = createFixture(
                "supervisor-b",
                new BigDecimal("100.00")
        );

        mockMvc().perform(
                        get(hoursUrl(companyB.internship().getId()))
                                .with(httpBasic(
                                        companyA.supervisor().getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void missingInternshipReturnsNotFound()
            throws Exception {

        Fixture fixture = createFixture(
                "missing",
                new BigDecimal("100.00")
        );

        mockMvc().perform(
                        get(hoursUrl(Long.MAX_VALUE))
                                .with(httpBasic(
                                        fixture.admin().getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isNotFound());
    }

    @Test
    void unauthenticatedUserCannotViewHours()
            throws Exception {

        Fixture fixture = createFixture(
                "unauthenticated",
                new BigDecimal("100.00")
        );

        mockMvc().perform(
                        get(hoursUrl(fixture.internship().getId()))
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    void disabledAdminCannotViewHours()
            throws Exception {

        Fixture fixture = createFixture(
                "disabled",
                new BigDecimal("100.00")
        );

        fixture.admin().setEnabled(false);
        userRepository.saveAndFlush(fixture.admin());

        mockMvc().perform(
                        get(hoursUrl(fixture.internship().getId()))
                                .with(httpBasic(
                                        fixture.admin().getEmail(),
                                        PASSWORD
                                ))
                )
                .andExpect(status().isUnauthorized());
    }
}
