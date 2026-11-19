package za.co.kgosix.learn.controller;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import za.co.kgosix.learn.config.LegalVersions;
import za.co.kgosix.learn.dto.*;
import za.co.kgosix.learn.service.BusinessRegistrationService;

import java.util.Map;

@RestController
@RequestMapping("/api/business-registrations")
public class BusinessRegistrationController {

    private final BusinessRegistrationService registrationService;

    public BusinessRegistrationController(
            BusinessRegistrationService registrationService
    ) {

        this.registrationService = registrationService;
    }

    // =========================================================
    // GET LEGAL DOCUMENT VERSIONS
    // =========================================================

    @GetMapping("/legal-versions")
    public ResponseEntity<Map<String, String>> getLegalVersions() {

        return ResponseEntity.ok(Map.of(

                "termsVersion",
                LegalVersions.TERMS_VERSION,

                "privacyPolicyVersion",
                LegalVersions.PRIVACY_POLICY_VERSION
        ));
    }

    // =========================================================
    // REGISTER BUSINESS
    // =========================================================

    @PostMapping
    public ResponseEntity<Map<String, String>> registerBusiness(
            @Valid @RequestBody BusinessRegistrationRequest request
    ) {

        registrationService.registerBusiness(request);

        return ResponseEntity.accepted().body(Map.of(

                "message",

                "If your registration is eligible, "
                        + "you will receive a verification email. "
                        + "Verify your email to continue setting "
                        + "up your WorkTrail account."
        ));
    }

    // =========================================================
    // VERIFY EMAIL AND ALLOW ACCOUNT ACTIVATION
    // =========================================================

    @PostMapping("/verify-email")
    public ResponseEntity<Map<String, String>> verifyEmail(
            @Valid @RequestBody BusinessEmailVerificationRequest request
    ) {

        registrationService.verifyEmail(request.token());

        return ResponseEntity.ok(Map.of(

                "message",

                "Email verified successfully. "
                        + "Check your inbox for account activation "
                        + "instructions. No manual approval is required."
        ));
    }

    // =========================================================
    // ACTIVATE BUSINESS ACCOUNT
    // =========================================================

    @PostMapping("/activate")
    public ResponseEntity<Map<String, String>> activateAccount(
            @Valid @RequestBody BusinessAccountActivationRequest request
    ) {

        registrationService.activateAccount(request);

        return ResponseEntity.ok(Map.of(

                "message",

                "Your organisation account has been activated. "
                        + "You can now sign in to WorkTrail."
        ));
    }

    // =========================================================
    // RESEND REGISTRATION EMAIL
    // =========================================================

    @PostMapping("/resend-email")
    public ResponseEntity<Map<String, String>> resendEmail(
            @Valid @RequestBody BusinessRegistrationResendRequest request
    ) {

        registrationService.resendEmail(request);

        return ResponseEntity.accepted().body(Map.of(

                "message",

                "If an eligible registration exists, "
                        + "a new email will be requested. "
                        + "Please check your inbox and spam folder."
        ));
    }
}