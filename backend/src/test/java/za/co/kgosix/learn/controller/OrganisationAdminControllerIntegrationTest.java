
package za.co.kgosix.learn.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import za.co.kgosix.learn.entity.Organisation;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.repository.OrganisationRepository;
import za.co.kgosix.learn.repository.UserRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class OrganisationAdminControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OrganisationRepository organisationRepository;

    @Autowired
    private UserRepository userRepository;

    private Organisation createTestOrganisation() {
        Organisation organisation = new Organisation();
        organisation.setName("Administrator Test Organisation");
        organisation.setContactEmail("admin-test@example.test");

        return organisationRepository.saveAndFlush(organisation);
    }

    private String createAdminJson(Long organisationId) {
        return """
                {
                    "organisationId": %d,
                    "fullName": "Test Organisation Admin",
                    "email": "orgadmin@example.test",
                    "password": "SecurePassword123!"
                }
                """.formatted(organisationId);
    }

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    void platformAdminCanCreateOrganisationAdmin() throws Exception {
        Organisation organisation = createTestOrganisation();

        mockMvc.perform(
                        post("/api/organisation-admins")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(createAdminJson(organisation.getId()))
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.organisationId")
                        .value(organisation.getId()))
                .andExpect(jsonPath("$.fullName")
                        .value("Test Organisation Admin"))
                .andExpect(jsonPath("$.email")
                        .value("orgadmin@example.test"))
                .andExpect(jsonPath("$.role")
                        .value("ADMIN"))
                .andExpect(jsonPath("$.enabled")
                        .value(true))
                .andExpect(jsonPath("$.passwordHash")
                        .doesNotExist())
                .andExpect(jsonPath("$.password")
                        .doesNotExist());

        User createdUser = userRepository
                .findByEmailIgnoreCase("orgadmin@example.test")
                .orElseThrow();

        assertEquals(UserRole.ADMIN, createdUser.getRole());
        assertEquals(
                organisation.getId(),
                createdUser.getOrganisationId()
        );

        assertNotEquals(
                "SecurePassword123!",
                createdUser.getPasswordHash()
        );
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void organisationAdminCannotCreateAnotherAdmin() throws Exception {
        Organisation organisation = createTestOrganisation();

        mockMvc.perform(
                        post("/api/organisation-admins")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(createAdminJson(organisation.getId()))
                )
                .andExpect(status().isForbidden());

        assertFalse(
                userRepository.existsByEmailIgnoreCase(
                        "orgadmin@example.test"
                )
        );
    }

    @Test
    @WithMockUser(roles = "SUPERVISOR")
    void supervisorCannotCreateOrganisationAdmin() throws Exception {
        Organisation organisation = createTestOrganisation();

        mockMvc.perform(
                        post("/api/organisation-admins")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(createAdminJson(organisation.getId()))
                )
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "INTERN")
    void internCannotCreateOrganisationAdmin() throws Exception {
        Organisation organisation = createTestOrganisation();

        mockMvc.perform(
                        post("/api/organisation-admins")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(createAdminJson(organisation.getId()))
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedUserCannotCreateOrganisationAdmin()
            throws Exception {

        Organisation organisation = createTestOrganisation();

        mockMvc.perform(
                        post("/api/organisation-admins")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(createAdminJson(organisation.getId()))
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    void missingCsrfTokenIsRejected() throws Exception {
        Organisation organisation = createTestOrganisation();

        mockMvc.perform(
                        post("/api/organisation-admins")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(createAdminJson(organisation.getId()))
                )
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    void invalidEmailIsRejected() throws Exception {
        Organisation organisation = createTestOrganisation();

        String json = """
                {
                    "organisationId": %d,
                    "fullName": "Test Admin",
                    "email": "invalid-email",
                    "password": "SecurePassword123!"
                }
                """.formatted(organisation.getId());

        mockMvc.perform(
                        post("/api/organisation-admins")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json)
                )
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    void shortPasswordIsRejected() throws Exception {
        Organisation organisation = createTestOrganisation();

        String json = """
                {
                    "organisationId": %d,
                    "fullName": "Test Admin",
                    "email": "orgadmin@example.test",
                    "password": "short"
                }
                """.formatted(organisation.getId());

        mockMvc.perform(
                        post("/api/organisation-admins")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json)
                )
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    void missingOrganisationIdIsRejected() throws Exception {

        String json = """
                {
                    "fullName": "Test Admin",
                    "email": "orgadmin@example.test",
                    "password": "SecurePassword123!"
                }
                """;

        mockMvc.perform(
                        post("/api/organisation-admins")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json)
                )
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    void nonexistentOrganisationDoesNotCreateAccount()
            throws Exception {

        mockMvc.perform(
                        post("/api/organisation-admins")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(createAdminJson(Long.MAX_VALUE))
                )
                .andExpect(result -> {
                    int status = result.getResponse().getStatus();

                    assertTrue(
                            status >= 400,
                            "Expected an error for a nonexistent organisation"
                    );
                });

        assertFalse(
                userRepository.existsByEmailIgnoreCase(
                        "orgadmin@example.test"
                )
        );
    }
}
