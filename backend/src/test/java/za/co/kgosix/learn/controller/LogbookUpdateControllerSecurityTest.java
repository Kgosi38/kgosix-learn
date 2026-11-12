
package za.co.kgosix.learn.controller;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class LogbookUpdateControllerSecurityTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc() {
        return MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    private static final String UPDATE_BODY = """
            {
              "activities": "Updated internship activities",
              "hoursWorked": 7.50
            }
            """;

    @Test
    void unauthenticatedUserCannotUpdateEntry()
            throws Exception {

        mockMvc().perform(
                put("/api/logbook-entries/999999")
                        .contentType("application/json")
                        .content(UPDATE_BODY)
                        .with(csrf())
        ).andExpect(status().isUnauthorized());
    }

    @Test
    void supervisorCannotUpdateEntry()
            throws Exception {

        mockMvc().perform(
                put("/api/logbook-entries/999999")
                        .with(user("supervisor")
                                .roles("SUPERVISOR"))
                        .with(csrf())
                        .contentType("application/json")
                        .content(UPDATE_BODY)
        ).andExpect(status().isForbidden());
    }

    @Test
    void organisationAdminCannotUpdateEntry()
            throws Exception {

        mockMvc().perform(
                put("/api/logbook-entries/999999")
                        .with(user("admin")
                                .roles("ADMIN"))
                        .with(csrf())
                        .contentType("application/json")
                        .content(UPDATE_BODY)
        ).andExpect(status().isForbidden());
    }

    @Test
    void platformAdminCannotUpdateEntry()
            throws Exception {

        mockMvc().perform(
                put("/api/logbook-entries/999999")
                        .with(user("platform-admin")
                                .roles("PLATFORM_ADMIN"))
                        .with(csrf())
                        .contentType("application/json")
                        .content(UPDATE_BODY)
        ).andExpect(status().isForbidden());
    }

    @Test
    void internCannotUpdateEntryWithoutCsrfToken()
            throws Exception {

        mockMvc().perform(
                put("/api/logbook-entries/999999")
                        .with(user("intern")
                                .roles("INTERN"))
                        .contentType("application/json")
                        .content(UPDATE_BODY)
        ).andExpect(status().isForbidden());
    }
}
