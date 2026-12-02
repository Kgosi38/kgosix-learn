package za.co.kgosix.learn.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import za.co.kgosix.learn.entity.Organisation;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.entity.UserInvitation;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.enums.InvitationStatus;
import za.co.kgosix.learn.repository.OrganisationRepository;
import za.co.kgosix.learn.repository.UserRepository;
import za.co.kgosix.learn.repository.UserInvitationRepository;
import za.co.kgosix.learn.service.RegistrationTokenService;
import java.time.OffsetDateTime;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class OrganisationInvitationControllerIntegrationTest {
    private static final String ENDPOINT = "/api/organisation/invitations";
    private static final String ACCEPT = "/api/invitations/accept";
    private static final String ADMIN = "invitation-admin@example.test";
    private static final String EMAIL = "invited-user@example.test";
    private static final String PASSWORD = "StrongTestPassword123!";
    @Autowired private MockMvc mockMvc;
    @Autowired private OrganisationRepository organisationRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private UserInvitationRepository invitationRepository;
    @Autowired private RegistrationTokenService tokenService;
    @Autowired private PasswordEncoder passwordEncoder;

    private User admin(String email) {
        Organisation organisation = new Organisation();
        organisation.setName("Invitation test " + email);
        organisation.setContactEmail(email);
        organisationRepository.saveAndFlush(organisation);
        return userRepository.saveAndFlush(new User(organisation.getId(), "Test Admin", email, "test-password-hash", UserRole.ADMIN));
    }
    private String invitationJson(String role) {
        return """
                {"fullName":"Invited User","email":"%s","role":"%s"}
                """.formatted(EMAIL, role);
    }
    private String acceptanceJson(String token) {
        return """
                {"token":"%s","password":"%s","confirmPassword":"%s"}
                """.formatted(token, PASSWORD, PASSWORD);
    }
    private UserInvitation seed(User administrator, String token, OffsetDateTime expiry, OffsetDateTime sent, UserRole role) {
        return invitationRepository.saveAndFlush(new UserInvitation(administrator.getOrganisationId(), administrator.getId(), "Invited User", EMAIL, role, tokenService.hashToken(token), expiry, sent));
    }
    private void verifyCreation(String role) throws Exception {
        User administrator = admin(ADMIN);
        mockMvc.perform(post(ENDPOINT).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(invitationJson(role)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.role").value(role))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.tokenHash").doesNotExist()).andExpect(jsonPath("$.token").doesNotExist());
        var invitations = invitationRepository.findByOrganisationIdOrderByCreatedAtDesc(administrator.getOrganisationId());
        assertEquals(1, invitations.size());
        assertTrue(invitations.get(0).getTokenHash().matches("[0-9a-f]{64}"));
        assertFalse(userRepository.existsByEmailIgnoreCase(EMAIL));
    }
    @Test @WithMockUser(username=ADMIN, roles="ADMIN")
    void adminCanInviteIntern() throws Exception { verifyCreation("INTERN"); }
    @Test @WithMockUser(username=ADMIN, roles="ADMIN")
    void adminCanInviteSupervisor() throws Exception { verifyCreation("SUPERVISOR"); }
    @Test @WithMockUser(username=ADMIN, roles="ADMIN")
    void existingAccountCannotBeInvited() throws Exception {
        User administrator = admin(ADMIN);
        userRepository.saveAndFlush(new User(administrator.getOrganisationId(), "Existing User", EMAIL, "test-password-hash", UserRole.INTERN));
        mockMvc.perform(post(ENDPOINT).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(invitationJson("INTERN"))).andExpect(status().isConflict());
    }
    @Test @WithMockUser(username=ADMIN, roles="ADMIN")
    void duplicatePendingInvitationIsRejected() throws Exception {
        admin(ADMIN);
        mockMvc.perform(post(ENDPOINT).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(invitationJson("INTERN"))).andExpect(status().isCreated());
        mockMvc.perform(post(ENDPOINT).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(invitationJson("INTERN"))).andExpect(status().isConflict());
    }
    @Test @WithMockUser(username=ADMIN, roles="ADMIN")
    void adminCannotInviteAdmin() throws Exception {
        admin(ADMIN);
        mockMvc.perform(post(ENDPOINT).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(invitationJson("ADMIN"))).andExpect(status().isBadRequest());
    }
    @Test @WithMockUser(username=ADMIN, roles="ADMIN")
    void adminCannotInvitePlatformAdmin() throws Exception {
        admin(ADMIN);
        mockMvc.perform(post(ENDPOINT).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(invitationJson("PLATFORM_ADMIN"))).andExpect(status().isBadRequest());
    }
    @Test @WithMockUser(username=ADMIN, roles="ADMIN")
    void otherOrganisationCannotAccessInvitation() throws Exception {
        admin(ADMIN);
        User other = admin("other-invitation-admin@example.test");
        var now = OffsetDateTime.now();
        var invitation = seed(other, tokenService.generateToken(), now.plusHours(48), now.minusMinutes(10), UserRole.INTERN);
        mockMvc.perform(get(ENDPOINT)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(get(ENDPOINT + "/" + invitation.getId())).andExpect(status().isNotFound());
        mockMvc.perform(post(ENDPOINT + "/" + invitation.getId() + "/cancel").with(csrf())).andExpect(status().isNotFound());
        mockMvc.perform(post(ENDPOINT + "/" + invitation.getId() + "/resend").with(csrf())).andExpect(status().isNotFound());
    }
    @Test
    void acceptanceCreatesAccountAndPreventsTokenReuse() throws Exception {
        User administrator = admin(ADMIN);
        String token = tokenService.generateToken();
        var now = OffsetDateTime.now();
        var invitation = seed(administrator, token, now.plusHours(48), now, UserRole.INTERN);
        mockMvc.perform(post(ACCEPT).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(acceptanceJson(token))).andExpect(status().isOk());
        User created = userRepository.findByEmailIgnoreCase(EMAIL).orElseThrow();
        assertEquals(administrator.getOrganisationId(), created.getOrganisationId());
        assertEquals(UserRole.INTERN, created.getRole());
        assertTrue(created.isEnabled());
        assertTrue(passwordEncoder.matches(PASSWORD, created.getPasswordHash()));
        assertEquals(InvitationStatus.ACCEPTED, invitation.getStatus());
        assertNull(invitation.getTokenHash());
        assertEquals(created.getId(), invitation.getAcceptedUserId());
        mockMvc.perform(post(ACCEPT).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(acceptanceJson(token))).andExpect(status().isBadRequest());
    }
    @Test
    void expiredInvitationCannotBeAccepted() throws Exception {
        User administrator = admin(ADMIN);
        String token = tokenService.generateToken();
        var now = OffsetDateTime.now();
        seed(administrator, token, now.minusMinutes(1), now.minusHours(49), UserRole.INTERN);
        mockMvc.perform(post(ACCEPT).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(acceptanceJson(token))).andExpect(status().isBadRequest());
        assertFalse(userRepository.existsByEmailIgnoreCase(EMAIL));
    }
    @Test @WithMockUser(username=ADMIN, roles="ADMIN")
    void cancelledInvitationCannotBeAccepted() throws Exception {
        User administrator = admin(ADMIN);
        String token = tokenService.generateToken();
        var now = OffsetDateTime.now();
        var invitation = seed(administrator, token, now.plusHours(48), now, UserRole.INTERN);
        mockMvc.perform(post(ENDPOINT + "/" + invitation.getId() + "/cancel").with(csrf())).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("REVOKED"));
        mockMvc.perform(post(ACCEPT).with(anonymous()).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(acceptanceJson(token))).andExpect(status().isBadRequest());
        assertFalse(userRepository.existsByEmailIgnoreCase(EMAIL));
    }
    @Test @WithMockUser(username=ADMIN, roles="ADMIN")
    void resendCooldownIsEnforced() throws Exception {
        User administrator = admin(ADMIN);
        var now = OffsetDateTime.now();
        var invitation = seed(administrator, tokenService.generateToken(), now.plusHours(48), now, UserRole.INTERN);
        mockMvc.perform(post(ENDPOINT + "/" + invitation.getId() + "/resend").with(csrf())).andExpect(status().isTooManyRequests());
    }
    @Test @WithMockUser(username=ADMIN, roles="ADMIN")
    void resendRotatesToken() throws Exception {
        User administrator = admin(ADMIN);
        String token = tokenService.generateToken();
        var now = OffsetDateTime.now();
        var invitation = seed(administrator, token, now.plusHours(47), now.minusHours(1), UserRole.INTERN);
        mockMvc.perform(post(ENDPOINT + "/" + invitation.getId() + "/resend").with(csrf())).andExpect(status().isOk());
        assertNotEquals(tokenService.hashToken(token), invitation.getTokenHash());
        mockMvc.perform(post(ACCEPT).with(anonymous()).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(acceptanceJson(token))).andExpect(status().isBadRequest());
    }
    @Test @WithMockUser(roles="INTERN")
    void internCannotInviteUsers() throws Exception {
        mockMvc.perform(post(ENDPOINT).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(invitationJson("INTERN"))).andExpect(status().isForbidden());
    }
    @Test @WithMockUser(username=ADMIN, roles="ADMIN")
    void invitationWithoutCsrfIsDenied() throws Exception {
        admin(ADMIN);
        mockMvc.perform(post(ENDPOINT).contentType(MediaType.APPLICATION_JSON).content(invitationJson("INTERN"))).andExpect(status().isForbidden());
    }
}
