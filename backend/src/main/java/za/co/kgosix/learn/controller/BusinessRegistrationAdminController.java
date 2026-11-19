package za.co.kgosix.learn.controller;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import za.co.kgosix.learn.dto.BusinessRegistrationResponse;
import za.co.kgosix.learn.dto.BusinessRegistrationRejectionRequest;
import za.co.kgosix.learn.enums.BusinessRegistrationStatus;
import za.co.kgosix.learn.service.BusinessRegistrationService;

import java.util.List;

@RestController
@RequestMapping("/api/platform/business-registrations")
public class BusinessRegistrationAdminController {

    private final BusinessRegistrationService registrationService;

    public BusinessRegistrationAdminController(
            BusinessRegistrationService registrationService
    ) {
        this.registrationService = registrationService;
    }

    @GetMapping
    public ResponseEntity<List<BusinessRegistrationResponse>>
    getRegistrations(
            @RequestParam(required = false)
            BusinessRegistrationStatus status
    ) {

        if (status == null) {

            return ResponseEntity.ok(
                    registrationService.getAllRegistrations()
            );
        }

        return ResponseEntity.ok(
                registrationService.getRegistrationsByStatus(status)
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<BusinessRegistrationResponse>
    getRegistration(
            @PathVariable Long id
    ) {

        return ResponseEntity.ok(
                registrationService.getRegistration(id)
        );
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<BusinessRegistrationResponse>
    approveRegistration(
            @PathVariable Long id
    ) {

        return ResponseEntity.ok(
                registrationService.approveRegistration(id)
        );
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<BusinessRegistrationResponse>
    rejectRegistration(
            @PathVariable Long id,

            @Valid @RequestBody
            BusinessRegistrationRejectionRequest request
    ) {

        return ResponseEntity.ok(
                registrationService.rejectRegistration(id, request)
        );
    }
}