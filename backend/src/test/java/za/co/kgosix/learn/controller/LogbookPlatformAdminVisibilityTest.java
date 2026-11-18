
package za.co.kgosix.learn.controller;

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

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class LogbookPlatformAdminVisibilityTest {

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

    // =========================================================
    // SESSION AUTHENTICATION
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
    // PLATFORM ADMIN LOGBOOK VISIBILITY
    // =========================================================

    @Test
    void platformAdminCanViewLogbooksAcrossOrganisations()
            throws Exception {

        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        // Create platform administrator.

        User platformAdmin = userRepository.saveAndFlush(
                new User(
                        null,
                        "Platform Administrator",
                        "platform-logbook-" + suffix + "@example.test",
                        passwordEncoder.encode(PASSWORD),
                        UserRole.PLATFORM_ADMIN
                )
        );

        // Create organisation.

        Organisation organisation = new Organisation();

        organisation.setName("Platform Visibility Test");

        organisation.setContactEmail(
                "platform-org-" + suffix + "@example.test"
        );

        organisation = organisationRepository.saveAndFlush(
                organisation
        );

        // Create intern.

        User intern = userRepository.saveAndFlush(
                new User(
                        organisation.getId(),
                        "Test Intern",
                        "platform-intern-" + suffix + "@example.test",
                        passwordEncoder.encode(PASSWORD),
                        UserRole.INTERN
                )
        );

        // Create supervisor.

        User supervisor = userRepository.saveAndFlush(
                new User(
                        organisation.getId(),
                        "Test Supervisor",
                        "platform-supervisor-" + suffix + "@example.test",
                        passwordEncoder.encode(PASSWORD),
                        UserRole.SUPERVISOR
                )
        );

        // Create internship.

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

        // Create draft logbook entry.

        logbookEntryRepository.saveAndFlush(
                new LogbookEntry(
                        internship.getId(),
                        LocalDate.now().minusDays(1),
                        "Completed backend API development",
                        new BigDecimal("8.00")
                )
        );

        // Authenticate using the real login endpoint.

        MockMvc mvc = mockMvc();

        MockHttpSession platformAdminSession =
                loginAndGetSession(mvc, platformAdmin);

        // Verify platform administrator can view the entry.

        mvc.perform(
                        get(
                                "/api/logbook-entries/internship/"
                                        + internship.getId()
                        )
                                .session(platformAdminSession)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].internshipId")
                        .value(internship.getId()))
                .andExpect(jsonPath("$[0].status")
                        .value("DRAFT"));
    }
}
