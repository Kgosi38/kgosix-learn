
package za.co.kgosix.learn.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import za.co.kgosix.learn.entity.Organisation;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.repository.OrganisationRepository;
import za.co.kgosix.learn.repository.UserRepository;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class OrganisationProfileControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OrganisationRepository organisationRepository;

    @Autowired
    private UserRepository userRepository;

    // --------------------------------------------------
    // TEST HELPERS
    // --------------------------------------------------

    private Organisation createOrganisation(
            String name,
            String email
    ) {
        Organisation organisation = new Organisation();

        organisation.setName(name);
        organisation.setContactEmail(email);

        return organisationRepository.saveAndFlush(organisation);
    }

    private User createUser(
            Organisation organisation,
            String email,
            UserRole role
    ) {
        User user = new User(
                organisation.getId(),
                "Test User",
                email,
                "test-password-hash",
                role
        );

        return userRepository.saveAndFlush(user);
    }

    // --------------------------------------------------
    // TEST 1: ADMIN CAN VIEW OWN ORGANISATION
    // --------------------------------------------------

    @Test
    @WithMockUser(
            username = "own-org-admin@example.test",
            roles = "ADMIN"
    )
    void organisationAdminCanViewOwnOrganisation()
            throws Exception {

        Organisation organisation = createOrganisation(
                "Own Organisation",
                "own-org@example.test"
        );

        createUser(
                organisation,
                "own-org-admin@example.test",
                UserRole.ADMIN
        );

        mockMvc.perform(get("/api/organisation/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(organisation.getId()))
                .andExpect(jsonPath("$.name")
                        .value("Own Organisation"))
                .andExpect(jsonPath("$.contactEmail")
                        .value("own-org@example.test"));
    }

    // --------------------------------------------------
    // TEST 2: ORGANISATION DATA IS ISOLATED
    // --------------------------------------------------

    @Test
    @WithMockUser(
            username = "isolated-admin@example.test",
            roles = "ADMIN"
    )
    void organisationAdminCannotSeeAnotherOrganisation()
            throws Exception {

        Organisation ownOrganisation = createOrganisation(
                "Organisation Alpha",
                "alpha@example.test"
        );

        Organisation otherOrganisation = createOrganisation(
                "Organisation Beta",
                "beta@example.test"
        );

        assertNotEquals(
                ownOrganisation.getId(),
                otherOrganisation.getId()
        );

        createUser(
                ownOrganisation,
                "isolated-admin@example.test",
                UserRole.ADMIN
        );

        mockMvc.perform(get("/api/organisation/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(ownOrganisation.getId()))
                .andExpect(jsonPath("$.name")
                        .value("Organisation Alpha"));
    }

    // --------------------------------------------------
    // TEST 3: PLATFORM ADMIN IS DENIED
    // --------------------------------------------------

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    void platformAdminCannotAccessOrganisationProfile()
            throws Exception {

        mockMvc.perform(get("/api/organisation/me"))
                .andExpect(status().isForbidden());
    }

    // --------------------------------------------------
    // TEST 4: SUPERVISOR IS DENIED
    // --------------------------------------------------

    @Test
    @WithMockUser(roles = "SUPERVISOR")
    void supervisorCannotAccessOrganisationProfile()
            throws Exception {

        mockMvc.perform(get("/api/organisation/me"))
                .andExpect(status().isForbidden());
    }

    // --------------------------------------------------
    // TEST 5: INTERN IS DENIED
    // --------------------------------------------------

    @Test
    @WithMockUser(roles = "INTERN")
    void internCannotAccessOrganisationProfile()
            throws Exception {

        mockMvc.perform(get("/api/organisation/me"))
                .andExpect(status().isForbidden());
    }

    // --------------------------------------------------
    // TEST 6: UNAUTHENTICATED USER IS DENIED
    // --------------------------------------------------

    @Test
    void unauthenticatedUserCannotAccessOrganisationProfile()
            throws Exception {

        mockMvc.perform(get("/api/organisation/me"))
                .andExpect(status().isUnauthorized());
    }

    // --------------------------------------------------
    // TEST 7: MISSING DATABASE USER IS REJECTED
    // --------------------------------------------------

    @Test
    @WithMockUser(
            username = "missing-admin@example.test",
            roles = "ADMIN"
    )
    void authenticatedUserMissingFromDatabaseIsRejected()
            throws Exception {

        mockMvc.perform(get("/api/organisation/me"))
                .andExpect(status().isUnauthorized());
    }

    // --------------------------------------------------
    // TEST 8: DISABLED ADMIN IS DENIED
    // --------------------------------------------------

    @Test
    @WithMockUser(
            username = "disabled-admin@example.test",
            roles = "ADMIN"
    )
    void disabledOrganisationAdminCannotAccessProfile()
            throws Exception {

        Organisation organisation = createOrganisation(
                "Disabled Admin Organisation",
                "disabled-org@example.test"
        );

        User user = createUser(
                organisation,
                "disabled-admin@example.test",
                UserRole.ADMIN
        );

        user.setEnabled(false);
        userRepository.saveAndFlush(user);

        mockMvc.perform(get("/api/organisation/me"))
                .andExpect(status().isForbidden());
    }

    // --------------------------------------------------
    // TEST 9: DATABASE REJECTS ADMIN WITHOUT ORGANISATION
    // --------------------------------------------------

    @Test
    void databaseRejectsAdminWithoutOrganisation() {

        User user = new User(
                null,
                "Unassigned Admin",
                "unassigned-admin@example.test",
                "test-password-hash",
                UserRole.ADMIN
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> userRepository.saveAndFlush(user)
        );
    }
}
