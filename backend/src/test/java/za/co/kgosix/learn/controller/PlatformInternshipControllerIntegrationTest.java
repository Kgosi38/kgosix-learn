package za.co.kgosix.learn.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PlatformInternshipControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    void platformAdministratorCanReadPaginatedInternshipOversight() throws Exception {
        mockMvc.perform(get("/api/platform/internships"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").isNumber())
                .andExpect(jsonPath("$.totalPages").isNumber());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void organisationAdministratorCannotReadPlatformInternshipOversight() throws Exception {
        mockMvc.perform(get("/api/platform/internships"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedUserCannotReadPlatformInternshipOversight() throws Exception {
        mockMvc.perform(get("/api/platform/internships"))
                .andExpect(status().isUnauthorized());
    }
}
