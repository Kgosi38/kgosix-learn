package za.co.kgosix.learn.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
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
class PlatformDashboardControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    void platformAdministratorCanReadDashboardMetrics() throws Exception {
        mockMvc.perform(get("/api/platform/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.organisationCount").isNumber())
                .andExpect(jsonPath("$.userCount").isNumber())
                .andExpect(jsonPath("$.internshipCount").isNumber())
                .andExpect(jsonPath("$.activeInternshipCount").isNumber())
                .andExpect(jsonPath("$.pendingBusinessApplicationCount").isNumber());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void organisationAdministratorCannotReadPlatformDashboard() throws Exception {
        mockMvc.perform(get("/api/platform/dashboard"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedUserCannotReadPlatformDashboard() throws Exception {
        mockMvc.perform(get("/api/platform/dashboard"))
                .andExpect(status().isUnauthorized());
    }
}
