
package za.co.kgosix.learn.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import za.co.kgosix.learn.controller.OrganisationController;
import za.co.kgosix.learn.service.OrganisationService;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = OrganisationController.class)
@Import(SecurityConfig.class)
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrganisationService organisationService;

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    void platformAdminCanAccessOrganisations() throws Exception {
        mockMvc.perform(get("/api/organisations"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "INTERN")
    void internCannotAccessOrganisations() throws Exception {
        mockMvc.perform(get("/api/organisations"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedUserCannotAccessOrganisations() throws Exception {
        mockMvc.perform(get("/api/organisations"))
                .andExpect(status().isUnauthorized());
    }
}
