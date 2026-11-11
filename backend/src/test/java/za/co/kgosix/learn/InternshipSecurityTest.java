
package za.co.kgosix.learn;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import za.co.kgosix.learn.entity.Organisation;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.repository.OrganisationRepository;
import za.co.kgosix.learn.repository.UserRepository;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class InternshipSecurityTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private OrganisationRepository organisationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private MockMvc mockMvc() {
        return MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void unauthenticatedUserCannotViewInternships() throws Exception {
        mockMvc()
                .perform(get("/api/internships/mine"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "INTERN")
    void internCannotCreateInternship() throws Exception {
        mockMvc()
                .perform(post("/api/internships")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    void administratorCannotCreateInternshipWithoutCsrf()
            throws Exception {

        mockMvc()
                .perform(post("/api/internships")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    void administratorWithCsrfReachesValidation()
            throws Exception {

        mockMvc()
                .perform(post("/api/internships")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void organisationAdminCannotCreateInternshipForAnotherOrganisation()
            throws Exception {

        // Create Organisation A
        Organisation organisationA = new Organisation();
        organisationA.setName("Tenant Isolation Test A");
        organisationA.setContactEmail("tenant-a@example.test");

        organisationA = organisationRepository.saveAndFlush(
                organisationA
        );

        // Create Organisation B
        Organisation organisationB = new Organisation();
        organisationB.setName("Tenant Isolation Test B");
        organisationB.setContactEmail("tenant-b@example.test");

        organisationB = organisationRepository.saveAndFlush(
                organisationB
        );

        // Create an administrator belonging to Organisation A
        String adminEmail = "tenant-admin@example.test";
        String adminPassword = "TestPassword123!";

        User adminA = new User(
                organisationA.getId(),
                "Tenant Admin A",
                adminEmail,
                passwordEncoder.encode(adminPassword),
                UserRole.ADMIN
        );

        userRepository.saveAndFlush(adminA);

        // Attempt to create an internship for Organisation B
        String requestBody = """
                {
                  "organisationId": %d,
                  "internId": 999999,
                  "supervisorId": 999998,
                  "title": "Unauthorised Internship",
                  "startDate": "2026-11-11",
                  "endDate": "2027-05-11"
                }
                """.formatted(organisationB.getId());

        mockMvc()
                .perform(post("/api/internships")
                        .with(csrf())
                        .with(httpBasic(adminEmail, adminPassword))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isForbidden());
    }
}
