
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class LogbookUpdateControllerIntegrationTest {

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
            User otherIntern,
            LogbookEntry entry
    ) {
    }

    private User createUser(
            Long organisationId,
            String name,
            UserRole role
    ) {

        return userRepository.saveAndFlush(
                new User(
                        organisationId,
                        name,
                        "logbook-update-"
                                + UUID.randomUUID()
                                + "@example.test",
                        passwordEncoder.encode(PASSWORD),
                        role
                )
        );
    }

    private Fixture createFixture() {

        Organisation organisation = new Organisation();

        organisation.setName(
                "Logbook Update Organisation " + UUID.randomUUID()
        );

        organisation.setContactEmail(
                "logbook-update-org-"
                        + UUID.randomUUID()
                        + "@example.test"
        );

        organisation = organisationRepository.saveAndFlush(
                organisation
        );

        User intern = createUser(
                organisation.getId(),
                "Assigned Intern",
                UserRole.INTERN
        );

        User supervisor = createUser(
                organisation.getId(),
                "Assigned Supervisor",
                UserRole.SUPERVISOR
        );

        User otherIntern = createUser(
                organisation.getId(),
                "Other Intern",
                UserRole.INTERN
        );

        Internship internship = internshipRepository.saveAndFlush(
                new Internship(
                        organisation.getId(),
                        intern.getId(),
                        supervisor.getId(),
                        "Backend Development Internship",
                        LocalDate.now().minusDays(30),
                        null
                )
        );

        LogbookEntry entry = logbookEntryRepository.saveAndFlush(
                new LogbookEntry(
                        internship.getId(),
                        LocalDate.now().minusDays(1),
                        "Original internship activities",
                        new BigDecimal("6.00")
                )
        );

        return new Fixture(
                intern,
                supervisor,
                otherIntern,
                entry
        );
    }

    private String updateUrl(Long entryId) {
        return "/api/logbook-entries/" + entryId;
    }

    private String submitUrl(Long entryId) {
        return "/api/logbook-entries/" + entryId + "/submit";
    }

    private String rejectUrl(Long entryId) {
        return "/api/logbook-entries/" + entryId + "/reject";
    }

    private String approveUrl(Long entryId) {
        return "/api/logbook-entries/" + entryId + "/approve";
    }

    private String updateBody(
            String activities,
            String hoursWorked,
            Long version
    ) {

        return """
                {
                  "activities": "%s",
                  "hoursWorked": %s,
                  "version": %d
                }
                """.formatted(
                activities,
                hoursWorked,
                version
        );
    }

    private String validUpdate(Fixture fixture) {
        return updateBody(
                "Corrected activities and completed API testing",
                "8.00",
                fixture.entry().getVersion()
        );
    }

    private void submitEntry(Fixture fixture) throws Exception {

        mockMvc().perform(
                post(submitUrl(fixture.entry().getId()))
                        .with(httpBasic(
                                fixture.intern().getEmail(),
                                PASSWORD
                        ))
                        .with(csrf())
        ).andExpect(status().isOk());
    }

    private void rejectEntry(Fixture fixture) throws Exception {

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
                                  "feedback": "Please correct your activities."
                                }
                                """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));
    }

    @Test
    void internCanUpdateOwnDraft() throws Exception {

        Fixture fixture = createFixture();

        long originalVersion = fixture.entry().getVersion();

        mockMvc().perform(
                        put(updateUrl(fixture.entry().getId()))
                                .with(httpBasic(
                                        fixture.intern().getEmail(),
                                        PASSWORD
                                ))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validUpdate(fixture))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.activities")
                        .value("Corrected activities and completed API testing"))
                .andExpect(jsonPath("$.hoursWorked").value(8.00))
                .andExpect(jsonPath("$.version")
                        .value(originalVersion + 1));
    }

    @Test
    void rejectedEntryCanBeEditedBackToDraft()
            throws Exception {

        Fixture fixture = createFixture();

        submitEntry(fixture);
        rejectEntry(fixture);

        mockMvc().perform(
                        put(updateUrl(fixture.entry().getId()))
                                .with(httpBasic(
                                        fixture.intern().getEmail(),
                                        PASSWORD
                                ))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validUpdate(fixture))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.supervisorFeedback").isEmpty());
    }

    @Test
    void correctedEntryCanBeResubmitted()
            throws Exception {

        Fixture fixture = createFixture();

        submitEntry(fixture);
        rejectEntry(fixture);

        mockMvc().perform(
                put(updateUrl(fixture.entry().getId()))
                        .with(httpBasic(
                                fixture.intern().getEmail(),
                                PASSWORD
                        ))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpdate(fixture))
        ).andExpect(status().isOk());

        mockMvc().perform(
                        post(submitUrl(fixture.entry().getId()))
                                .with(httpBasic(
                                        fixture.intern().getEmail(),
                                        PASSWORD
                                ))
                                .with(csrf())
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED"));
    }

    @Test
    void submittedEntryCannotBeEdited()
            throws Exception {

        Fixture fixture = createFixture();

        submitEntry(fixture);

        mockMvc().perform(
                put(updateUrl(fixture.entry().getId()))
                        .with(httpBasic(
                                fixture.intern().getEmail(),
                                PASSWORD
                        ))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpdate(fixture))
        ).andExpect(status().isConflict());
    }

    @Test
    void approvedEntryCannotBeEdited()
            throws Exception {

        Fixture fixture = createFixture();

        submitEntry(fixture);

        mockMvc().perform(
                post(approveUrl(fixture.entry().getId()))
                        .with(httpBasic(
                                fixture.supervisor().getEmail(),
                                PASSWORD
                        ))
                        .with(csrf())
        ).andExpect(status().isOk());

        mockMvc().perform(
                put(updateUrl(fixture.entry().getId()))
                        .with(httpBasic(
                                fixture.intern().getEmail(),
                                PASSWORD
                        ))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpdate(fixture))
        ).andExpect(status().isConflict());
    }

    @Test
    void otherInternCannotEditEntry()
            throws Exception {

        Fixture fixture = createFixture();

        mockMvc().perform(
                put(updateUrl(fixture.entry().getId()))
                        .with(httpBasic(
                                fixture.otherIntern().getEmail(),
                                PASSWORD
                        ))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpdate(fixture))
        ).andExpect(status().isForbidden());
    }

    @Test
    void crossOrganisationInternCannotEditEntry()
            throws Exception {

        Fixture organisationA = createFixture();
        Fixture organisationB = createFixture();

        mockMvc().perform(
                put(updateUrl(organisationB.entry().getId()))
                        .with(httpBasic(
                                organisationA.intern().getEmail(),
                                PASSWORD
                        ))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpdate(organisationB))
        ).andExpect(status().isForbidden());
    }

    @Test
    void blankActivitiesAreRejected()
            throws Exception {

        Fixture fixture = createFixture();

        mockMvc().perform(
                put(updateUrl(fixture.entry().getId()))
                        .with(httpBasic(
                                fixture.intern().getEmail(),
                                PASSWORD
                        ))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody(
                                "",
                                "8.00",
                                fixture.entry().getVersion()
                        ))
        ).andExpect(status().isBadRequest());
    }

    @Test
    void invalidHoursAreRejected()
            throws Exception {

        Fixture fixture = createFixture();

        mockMvc().perform(
                put(updateUrl(fixture.entry().getId()))
                        .with(httpBasic(
                                fixture.intern().getEmail(),
                                PASSWORD
                        ))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody(
                                "Completed API testing",
                                "25.00",
                                fixture.entry().getVersion()
                        ))
        ).andExpect(status().isBadRequest());
    }

    @Test
    void outdatedVersionIsRejected()
            throws Exception {

        Fixture fixture = createFixture();

        long originalVersion = fixture.entry().getVersion();

        mockMvc().perform(
                        put(updateUrl(fixture.entry().getId()))
                                .with(httpBasic(
                                        fixture.intern().getEmail(),
                                        PASSWORD
                                ))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(updateBody(
                                        "First successful update",
                                        "7.00",
                                        originalVersion
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version")
                        .value(originalVersion + 1));

        // Reuse the original version, simulating
        // a client that did not reload the entry.

        mockMvc().perform(
                put(updateUrl(fixture.entry().getId()))
                        .with(httpBasic(
                                fixture.intern().getEmail(),
                                PASSWORD
                        ))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody(
                                "Outdated second update",
                                "8.00",
                                originalVersion
                        ))
        ).andExpect(status().isConflict());
    }

    @Test
    void missingVersionIsRejected()
            throws Exception {

        Fixture fixture = createFixture();

        mockMvc().perform(
                put(updateUrl(fixture.entry().getId()))
                        .with(httpBasic(
                                fixture.intern().getEmail(),
                                PASSWORD
                        ))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "activities": "Completed API testing",
                                  "hoursWorked": 8.00
                                }
                                """)
        ).andExpect(status().isBadRequest());
    }

    @Test
    void negativeVersionIsRejected()
            throws Exception {

        Fixture fixture = createFixture();

        mockMvc().perform(
                put(updateUrl(fixture.entry().getId()))
                        .with(httpBasic(
                                fixture.intern().getEmail(),
                                PASSWORD
                        ))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody(
                                "Completed API testing",
                                "8.00",
                                -1L
                        ))
        ).andExpect(status().isBadRequest());
    }

    @Test
    void outdatedVersionCannotOverwriteNewerActivities()
            throws Exception {

        Fixture fixture = createFixture();

        long originalVersion = fixture.entry().getVersion();

        mockMvc().perform(
                put(updateUrl(fixture.entry().getId()))
                        .with(httpBasic(
                                fixture.intern().getEmail(),
                                PASSWORD
                        ))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody(
                                "Latest saved activities",
                                "7.50",
                                originalVersion
                        ))
        ).andExpect(status().isOk());

        mockMvc().perform(
                put(updateUrl(fixture.entry().getId()))
                        .with(httpBasic(
                                fixture.intern().getEmail(),
                                PASSWORD
                        ))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody(
                                "Stale activities",
                                "4.00",
                                originalVersion
                        ))
        ).andExpect(status().isConflict());

        LogbookEntry savedEntry = logbookEntryRepository
                .findById(fixture.entry().getId())
                .orElseThrow();

        org.junit.jupiter.api.Assertions.assertEquals(
                "Latest saved activities",
                savedEntry.getActivities()
        );

        org.junit.jupiter.api.Assertions.assertEquals(
                0,
                new BigDecimal("7.50")
                        .compareTo(savedEntry.getHoursWorked())
        );
    }
}
