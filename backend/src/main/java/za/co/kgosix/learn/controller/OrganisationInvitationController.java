package za.co.kgosix.learn.controller;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import za.co.kgosix.learn.dto.CreateInvitationRequest;
import za.co.kgosix.learn.dto.UserInvitationResponse;
import za.co.kgosix.learn.service.UserInvitationService;

import java.util.List;

@RestController
@RequestMapping("/api/organisation/invitations")
public class OrganisationInvitationController {

    private final UserInvitationService invitationService;

    public OrganisationInvitationController(
            UserInvitationService invitationService
    ) {
        this.invitationService = invitationService;
    }

    // CREATE INVITATION

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserInvitationResponse createInvitation(
            @Valid @RequestBody CreateInvitationRequest request
    ) {
        return invitationService.createInvitation(request);
    }

    // LIST ORGANISATION INVITATIONS

    @GetMapping
    public List<UserInvitationResponse> getInvitations() {

        return invitationService.getInvitations();
    }

    // GET INDIVIDUAL INVITATION

    @GetMapping("/{invitationId}")
    public UserInvitationResponse getInvitation(
            @PathVariable Long invitationId
    ) {
        return invitationService.getInvitation(invitationId);
    }

    // RESEND INVITATION

    @PostMapping("/{invitationId}/resend")
    public UserInvitationResponse resendInvitation(
            @PathVariable Long invitationId
    ) {
        return invitationService.resendInvitation(invitationId);
    }

    // CANCEL INVITATION

    @PostMapping("/{invitationId}/cancel")
    public UserInvitationResponse cancelInvitation(
            @PathVariable Long invitationId
    ) {
        return invitationService.cancelInvitation(invitationId);
    }
}