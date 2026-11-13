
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
import za.co.kgosix.learn.repository.OrganisationRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class OrganisationControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OrganisationRepository organisationRepository;

    private Organisation createTestOrganisation() {
        Organisation organisation = new Organisation();
        organisation.setName("Original Test Organisation");
        organisation.setContactEmail("original@example.test");

        return organisationRepository.saveAndFlush(organisation);
    }

    private String updateJson(String name, String email) {
        return """
                {
                    "name": "%s",
                    "contactEmail": "%s"
                }
                """.formatted(name, email);
    }

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    void platformAdminCanUpdateOrganisation() throws Exception {
        Organisation organisation = createTestOrganisation();

        mockMvc.perform(
                put("/api/organisations/{id}", organisation.getId())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson(
                                "Updated Test Organisation",
                                "updated@example.test"
                        ))
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(organisation.getId()))
                .andExpect(jsonPath("$.name").value(
                        "Updated Test Organisation"
                ))
                .andExpect(jsonPath("$.contactEmail").value(
                        "updated@example.test"
                ));

        organisationRepository.flush();

        Organisation updated = organisationRepository
                .findById(organisation.getId())
                .orElseThrow();

        assertEquals("Updated Test Organisation", updated.getName());
        assertEquals("updated@example.test", updated.getContactEmail());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void organisationAdminCannotUpdateOrganisation() throws Exception {
        Organisation organisation = createTestOrganisation();

        mockMvc.perform(
                put("/api/organisations/{id}", organisation.getId())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson(
                                "Unauthorised Update",
                                "unauthorised@example.test"
                        ))
        )
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedUserCannotUpdateOrganisation() throws Exception {
        Organisation organisation = createTestOrganisation();

        mockMvc.perform(
                put("/api/organisations/{id}", organisation.getId())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson(
                                "Unauthorised Update",
                                "unauthorised@example.test"
                        ))
        )
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    void updateWithoutCsrfTokenIsRejected() throws Exception {
        Organisation organisation = createTestOrganisation();

        mockMvc.perform(
                put("/api/organisations/{id}", organisation.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson(
                                "Updated Without CSRF",
                                "csrf@example.test"
                        ))
        )
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    void invalidEmailIsRejected() throws Exception {
        Organisation organisation = createTestOrganisation();

        mockMvc.perform(
                put("/api/organisations/{id}", organisation.getId())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson(
                                "Test Organisation",
                                "not-an-email"
                        ))
        )
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    void blankNameIsRejected() throws Exception {
        Organisation organisation = createTestOrganisation();

        mockMvc.perform(
                put("/api/organisations/{id}", organisation.getId())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson(
                                " ",
                                "valid@example.test"
                        ))
        )
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    void nonexistentOrganisationReturnsNotFound() throws Exception {
        mockMvc.perform(
                put("/api/organisations/{id}", Long.MAX_VALUE)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson(
                                "Missing Organisation",
                                "missing@example.test"
                        ))
        )
                .andExpect(status().isNotFound());
    }
}

