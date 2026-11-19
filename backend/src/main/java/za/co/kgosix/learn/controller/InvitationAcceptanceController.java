package za.co.kgosix.learn.controller;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;

import za.co.kgosix.learn.dto.AcceptInvitationRequest;
import za.co.kgosix.learn.service.UserInvitationService;

import java.util.Map;

@RestController
@RequestMapping("/api/invitations")
public class InvitationAcceptanceController {

    private final UserInvitationService invitationService;

    public InvitationAcceptanceController(
            UserInvitationService invitationService
    ) {
        this.invitationService = invitationService;
    }

    @PostMapping("/accept")
    public Map<String, String> acceptInvitation(
            @Valid @RequestBody AcceptInvitationRequest request
    ) {

        invitationService.acceptInvitation(request);

        return Map.of(
                "message",
                "Your WorkTrail account has been activated successfully. " +
                        "You can now sign in."
        );
    }
}