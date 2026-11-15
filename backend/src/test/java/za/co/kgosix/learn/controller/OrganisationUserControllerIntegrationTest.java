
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class OrganisationUserControllerIntegrationTest {

    private static final String ASSIGNABLE_ENDPOINT =
            "/api/organisation/users/assignable";

    private static final String REGISTRATION_ENDPOINT =
            "/api/organisation/users";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OrganisationRepository organisationRepository;

    @Autowired
    private UserRepository userRepository;

    // =========================================================
    // TEST HELPERS
    // =========================================================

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
            String name,
            String email,
            UserRole role
    ) {
        User user = new User(
                organisation.getId(),
                name,
                email,
                "test-password-hash",
                role
        );

        return userRepository.saveAndFlush(user);
    }

    private String registrationJson(
            Long organisationId,
            String fullName,
            String email,
            String role
    ) {
        String organisationValue =
                organisationId == null
                        ? "null"
                        : organisationId.toString();

        return """
                {
                  "organisationId": %s,
                  "fullName": "%s",
                  "email": "%s",
                  "password": "StrongTestPassword123!",
                  "role": "%s"
                }
                """.formatted(
                organisationValue,
                fullName,
                email,
                role
        );
    }

    // =========================================================
    // TEST 1: ADMIN CAN RETRIEVE ASSIGNABLE USERS
    // =========================================================

    @Test
    @WithMockUser(
            username = "assignable-admin@example.test",
            roles = "ADMIN"
    )
    void organisationAdminCanRetrieveAssignableUsers()
            throws Exception {

        Organisation organisation = createOrganisation(
                "Assignable Users Organisation",
                "assignable-org@example.test"
        );

        createUser(
                organisation,
                "Organisation Admin",
                "assignable-admin@example.test",
                UserRole.ADMIN
        );

        User intern = createUser(
                organisation,
                "Test Intern",
                "assignable-intern@example.test",
                UserRole.INTERN
        );

        User supervisor = createUser(
                organisation,
                "Test Supervisor",
                "assignable-supervisor@example.test",
                UserRole.SUPERVISOR
        );

        mockMvc.perform(get(ASSIGNABLE_ENDPOINT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id")
                        .value(intern.getId()))
                .andExpect(jsonPath("$[0].fullName")
                        .value("Test Intern"))
                .andExpect(jsonPath("$[0].role")
                        .value("INTERN"))
                .andExpect(jsonPath("$[1].id")
                        .value(supervisor.getId()))
                .andExpect(jsonPath("$[1].role")
                        .value("SUPERVISOR"));
    }

    // =========================================================
    // TEST 2: OTHER ORGANISATION USERS ARE EXCLUDED
    // =========================================================

    @Test
    @WithMockUser(
            username = "isolation-admin@example.test",
            roles = "ADMIN"
    )
    void usersFromOtherOrganisationsAreExcluded()
            throws Exception {

        Organisation ownOrganisation = createOrganisation(
                "Isolation Alpha",
                "isolation-alpha@example.test"
        );

        Organisation otherOrganisation = createOrganisation(
                "Isolation Beta",
                "isolation-beta@example.test"
        );

        createUser(
                ownOrganisation,
                "Isolation Admin",
                "isolation-admin@example.test",
                UserRole.ADMIN
        );

        User ownIntern = createUser(
                ownOrganisation,
                "Own Intern",
                "own-intern@example.test",
                UserRole.INTERN
        );

        createUser(
                otherOrganisation,
                "Other Intern",
                "other-intern@example.test",
                UserRole.INTERN
        );

        mockMvc.perform(get(ASSIGNABLE_ENDPOINT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id")
                        .value(ownIntern.getId()))
                .andExpect(jsonPath("$[0].fullName")
                        .value("Own Intern"));
    }

    // =========================================================
    // TEST 3: DISABLED USERS ARE EXCLUDED
    // =========================================================

    @Test
    @WithMockUser(
            username = "disabled-filter-admin@example.test",
            roles = "ADMIN"
    )
    void disabledUsersAreExcluded()
            throws Exception {

        Organisation organisation = createOrganisation(
                "Disabled Filter Organisation",
                "disabled-filter-org@example.test"
        );

        createUser(
                organisation,
                "Filter Admin",
                "disabled-filter-admin@example.test",
                UserRole.ADMIN
        );

        User disabledIntern = createUser(
                organisation,
                "Disabled Intern",
                "disabled-filter-intern@example.test",
                UserRole.INTERN
        );

        disabledIntern.setEnabled(false);
        userRepository.saveAndFlush(disabledIntern);

        mockMvc.perform(get(ASSIGNABLE_ENDPOINT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // =========================================================
    // TEST 4: ADMINISTRATORS ARE NOT ASSIGNABLE
    // =========================================================

    @Test
    @WithMockUser(
            username = "role-filter-admin@example.test",
            roles = "ADMIN"
    )
    void administratorsAreExcludedFromAssignableUsers()
            throws Exception {

        Organisation organisation = createOrganisation(
                "Role Filter Organisation",
                "role-filter-org@example.test"
        );

        createUser(
                organisation,
                "Role Filter Admin",
                "role-filter-admin@example.test",
                UserRole.ADMIN
        );

        mockMvc.perform(get(ASSIGNABLE_ENDPOINT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // =========================================================
    // TEST 5: RESPONSE DOES NOT EXPOSE SENSITIVE DATA
    // =========================================================

    @Test
    @WithMockUser(
            username = "privacy-admin@example.test",
            roles = "ADMIN"
    )
    void responseDoesNotExposeSensitiveUserFields()
            throws Exception {

        Organisation organisation = createOrganisation(
                "Privacy Organisation",
                "privacy-org@example.test"
        );

        createUser(
                organisation,
                "Privacy Admin",
                "privacy-admin@example.test",
                UserRole.ADMIN
        );

        createUser(
                organisation,
                "Privacy Intern",
                "privacy-intern@example.test",
                UserRole.INTERN
        );

        mockMvc.perform(get(ASSIGNABLE_ENDPOINT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").exists())
                .andExpect(jsonPath("$[0].fullName").exists())
                .andExpect(jsonPath("$[0].role").exists())
                .andExpect(jsonPath("$[0].email").doesNotExist())
                .andExpect(jsonPath("$[0].passwordHash").doesNotExist())
                .andExpect(jsonPath("$[0].organisationId").doesNotExist());
    }

    // =========================================================
    // TEST 6: INTERN IS DENIED
    // =========================================================

    @Test
    @WithMockUser(roles = "INTERN")
    void internCannotAccessAssignableUsers()
            throws Exception {

        mockMvc.perform(get(ASSIGNABLE_ENDPOINT))
                .andExpect(status().isForbidden());
    }

    // =========================================================
    // TEST 7: SUPERVISOR IS DENIED
    // =========================================================

    @Test
    @WithMockUser(roles = "SUPERVISOR")
    void supervisorCannotAccessAssignableUsers()
            throws Exception {

        mockMvc.perform(get(ASSIGNABLE_ENDPOINT))
                .andExpect(status().isForbidden());
    }

    // =========================================================
    // TEST 8: PLATFORM ADMIN IS DENIED
    // =========================================================

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    void platformAdminCannotAccessAssignableUsers()
            throws Exception {

        mockMvc.perform(get(ASSIGNABLE_ENDPOINT))
                .andExpect(status().isForbidden());
    }

    // =========================================================
    // TEST 9: UNAUTHENTICATED USER IS DENIED
    // =========================================================

    @Test
    void unauthenticatedUserCannotAccessAssignableUsers()
            throws Exception {

        mockMvc.perform(get(ASSIGNABLE_ENDPOINT))
                .andExpect(status().isUnauthorized());
    }

    // =========================================================
    // TEST 10: MISSING DATABASE ADMIN IS DENIED
    // =========================================================

    @Test
    @WithMockUser(
            username = "missing-assignable-admin@example.test",
            roles = "ADMIN"
    )
    void missingDatabaseAdminCannotAccessAssignableUsers()
            throws Exception {

        mockMvc.perform(get(ASSIGNABLE_ENDPOINT))
                .andExpect(status().isForbidden());
    }

    // =========================================================
    // TEST 11: DISABLED ADMIN IS DENIED
    // =========================================================

    @Test
    @WithMockUser(
            username = "disabled-assignable-admin@example.test",
            roles = "ADMIN"
    )
    void disabledAdminCannotAccessAssignableUsers()
            throws Exception {

        Organisation organisation = createOrganisation(
                "Disabled Admin Access Organisation",
                "disabled-admin-access@example.test"
        );

        User admin = createUser(
                organisation,
                "Disabled Admin",
                "disabled-assignable-admin@example.test",
                UserRole.ADMIN
        );

        admin.setEnabled(false);
        userRepository.saveAndFlush(admin);

        mockMvc.perform(get(ASSIGNABLE_ENDPOINT))
                .andExpect(status().isForbidden());
    }

    // =========================================================
    // TEST 12: ADMIN CAN REGISTER INTERN
    // =========================================================

    @Test
    @WithMockUser(
            username = "register-intern-admin@example.test",
            roles = "ADMIN"
    )
    void organisationAdminCanRegisterIntern()
            throws Exception {

        Organisation organisation = createOrganisation(
                "Intern Registration Organisation",
                "intern-registration-org@example.test"
        );

        createUser(
                organisation,
                "Registration Admin",
                "register-intern-admin@example.test",
                UserRole.ADMIN
        );

        mockMvc.perform(
                        post(REGISTRATION_ENDPOINT)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(registrationJson(
                                        null,
                                        "New Intern",
                                        "new-intern-registration@example.test",
                                        "INTERN"
                                ))
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.fullName")
                        .value("New Intern"))
                .andExpect(jsonPath("$.role")
                        .value("INTERN"))
                .andExpect(jsonPath("$.email").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.organisationId").doesNotExist());

        User created = userRepository
                .findByEmailIgnoreCase(
                        "new-intern-registration@example.test"
                )
                .orElseThrow();

        assertEquals(
                organisation.getId(),
                created.getOrganisationId()
        );

        assertEquals(UserRole.INTERN, created.getRole());
        assertTrue(created.isEnabled());
        assertNotEquals(
                "StrongTestPassword123!",
                created.getPasswordHash()
        );
    }

    // =========================================================
    // TEST 13: ADMIN CAN REGISTER SUPERVISOR
    // =========================================================

    @Test
    @WithMockUser(
            username = "register-supervisor-admin@example.test",
            roles = "ADMIN"
    )
    void organisationAdminCanRegisterSupervisor()
            throws Exception {

        Organisation organisation = createOrganisation(
                "Supervisor Registration Organisation",
                "supervisor-registration-org@example.test"
        );

        createUser(
                organisation,
                "Registration Admin",
                "register-supervisor-admin@example.test",
                UserRole.ADMIN
        );

        mockMvc.perform(
                        post(REGISTRATION_ENDPOINT)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(registrationJson(
                                        organisation.getId(),
                                        "New Supervisor",
                                        "new-supervisor-registration@example.test",
                                        "SUPERVISOR"
                                ))
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fullName")
                        .value("New Supervisor"))
                .andExpect(jsonPath("$.role")
                        .value("SUPERVISOR"));

        User created = userRepository
                .findByEmailIgnoreCase(
                        "new-supervisor-registration@example.test"
                )
                .orElseThrow();

        assertEquals(
                organisation.getId(),
                created.getOrganisationId()
        );

        assertEquals(UserRole.SUPERVISOR, created.getRole());
    }

    // =========================================================
    // TEST 14: ADMIN CANNOT CREATE PLATFORM ADMIN
    // =========================================================

    @Test
    @WithMockUser(
            username = "role-restriction-admin@example.test",
            roles = "ADMIN"
    )
    void organisationAdminCannotCreatePlatformAdmin()
            throws Exception {

        Organisation organisation = createOrganisation(
                "Role Restriction Organisation",
                "role-restriction-org@example.test"
        );

        createUser(
                organisation,
                "Role Restriction Admin",
                "role-restriction-admin@example.test",
                UserRole.ADMIN
        );

        mockMvc.perform(
                        post(REGISTRATION_ENDPOINT)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(registrationJson(
                                        null,
                                        "Forbidden Platform Admin",
                                        "forbidden-platform@example.test",
                                        "PLATFORM_ADMIN"
                                ))
                )
                .andExpect(status().isBadRequest());

        assertTrue(
                userRepository.findByEmailIgnoreCase(
                        "forbidden-platform@example.test"
                ).isEmpty()
        );
    }

    // =========================================================
    // TEST 15: ADMIN CANNOT CREATE ANOTHER ADMIN
    // =========================================================

    @Test
    @WithMockUser(
            username = "admin-role-check@example.test",
            roles = "ADMIN"
    )
    void organisationAdminCannotCreateAnotherAdmin()
            throws Exception {

        Organisation organisation = createOrganisation(
                "Admin Role Check Organisation",
                "admin-role-check-org@example.test"
        );

        createUser(
                organisation,
                "Role Check Admin",
                "admin-role-check@example.test",
                UserRole.ADMIN
        );

        mockMvc.perform(
                        post(REGISTRATION_ENDPOINT)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(registrationJson(
                                        null,
                                        "Forbidden Admin",
                                        "forbidden-admin@example.test",
                                        "ADMIN"
                                ))
                )
                .andExpect(status().isBadRequest());

        assertTrue(
                userRepository.findByEmailIgnoreCase(
                        "forbidden-admin@example.test"
                ).isEmpty()
        );
    }

    // =========================================================
    // TEST 16: CROSS-ORGANISATION REGISTRATION IS DENIED
    // =========================================================

    @Test
    @WithMockUser(
            username = "cross-org-admin@example.test",
            roles = "ADMIN"
    )
    void organisationAdminCannotRegisterUserInOtherOrganisation()
            throws Exception {

        Organisation ownOrganisation = createOrganisation(
                "Registration Own Organisation",
                "registration-own@example.test"
        );

        Organisation otherOrganisation = createOrganisation(
                "Registration Other Organisation",
                "registration-other@example.test"
        );

        createUser(
                ownOrganisation,
                "Cross Organisation Admin",
                "cross-org-admin@example.test",
                UserRole.ADMIN
        );

        mockMvc.perform(
                        post(REGISTRATION_ENDPOINT)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(registrationJson(
                                        otherOrganisation.getId(),
                                        "Cross Organisation Intern",
                                        "cross-org-intern@example.test",
                                        "INTERN"
                                ))
                )
                .andExpect(status().isForbidden());

        assertTrue(
                userRepository.findByEmailIgnoreCase(
                        "cross-org-intern@example.test"
                ).isEmpty()
        );
    }

    // =========================================================
    // TEST 17: INTERN CANNOT REGISTER USERS
    // =========================================================

    @Test
    @WithMockUser(roles = "INTERN")
    void internCannotRegisterUsers()
            throws Exception {

        mockMvc.perform(
                        post(REGISTRATION_ENDPOINT)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(registrationJson(
                                        null,
                                        "Forbidden Intern",
                                        "intern-denied@example.test",
                                        "INTERN"
                                ))
                )
                .andExpect(status().isForbidden());
    }

    // =========================================================
    // TEST 18: SUPERVISOR CANNOT REGISTER USERS
    // =========================================================

    @Test
    @WithMockUser(roles = "SUPERVISOR")
    void supervisorCannotRegisterUsers()
            throws Exception {

        mockMvc.perform(
                        post(REGISTRATION_ENDPOINT)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(registrationJson(
                                        null,
                                        "Forbidden Supervisor",
                                        "supervisor-denied@example.test",
                                        "SUPERVISOR"
                                ))
                )
                .andExpect(status().isForbidden());
    }

    // =========================================================
    // TEST 19: PLATFORM ADMIN CANNOT USE THIS ENDPOINT
    // =========================================================

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    void platformAdminCannotRegisterOrganisationUsers()
            throws Exception {

        mockMvc.perform(
                        post(REGISTRATION_ENDPOINT)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(registrationJson(
                                        null,
                                        "Forbidden Registration",
                                        "platform-denied@example.test",
                                        "INTERN"
                                ))
                )
                .andExpect(status().isForbidden());
    }

    // =========================================================
    // TEST 20: UNAUTHENTICATED REGISTRATION IS DENIED
    // =========================================================

    @Test
    void unauthenticatedUserCannotRegisterUsers()
            throws Exception {

        mockMvc.perform(
                        post(REGISTRATION_ENDPOINT)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(registrationJson(
                                        null,
                                        "Unauthenticated Registration",
                                        "unauthenticated-registration@example.test",
                                        "INTERN"
                                ))
                )
                .andExpect(status().isUnauthorized());
    }

    // =========================================================
    // TEST 21: MISSING CSRF TOKEN IS DENIED
    // =========================================================

    @Test
    @WithMockUser(
            username = "csrf-registration-admin@example.test",
            roles = "ADMIN"
    )
    void registrationWithoutCsrfTokenIsDenied()
            throws Exception {

        mockMvc.perform(
                        post(REGISTRATION_ENDPOINT)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(registrationJson(
                                        null,
                                        "CSRF Test Intern",
                                        "csrf-test-intern@example.test",
                                        "INTERN"
                                ))
                )
                .andExpect(status().isForbidden());
    }

    // =========================================================
    // TEST 22: DUPLICATE EMAIL IS REJECTED
    // =========================================================

    @Test
    @WithMockUser(
            username = "duplicate-registration-admin@example.test",
            roles = "ADMIN"
    )
    void duplicateEmailRegistrationIsRejected()
            throws Exception {

        Organisation organisation = createOrganisation(
                "Duplicate Registration Organisation",
                "duplicate-registration-org@example.test"
        );

        createUser(
                organisation,
                "Duplicate Registration Admin",
                "duplicate-registration-admin@example.test",
                UserRole.ADMIN
        );

        createUser(
                organisation,
                "Existing Intern",
                "existing-registration-intern@example.test",
                UserRole.INTERN
        );

        mockMvc.perform(
                        post(REGISTRATION_ENDPOINT)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(registrationJson(
                                        null,
                                        "Duplicate Intern",
                                        "existing-registration-intern@example.test",
                                        "INTERN"
                                ))
                )
                .andExpect(status().isConflict());
    }

    // =========================================================
    // TEST 23: MISSING DATABASE ADMIN IS DENIED
    // =========================================================

    @Test
    @WithMockUser(
            username = "missing-registration-admin@example.test",
            roles = "ADMIN"
    )
    void missingDatabaseAdminCannotRegisterUsers()
            throws Exception {

        mockMvc.perform(
                        post(REGISTRATION_ENDPOINT)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(registrationJson(
                                        null,
                                        "Unapproved Intern",
                                        "missing-admin-intern@example.test",
                                        "INTERN"
                                ))
                )
                .andExpect(status().isForbidden());
    }
}
