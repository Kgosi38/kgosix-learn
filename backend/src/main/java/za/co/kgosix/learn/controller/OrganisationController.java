
package za.co.kgosix.learn.controller;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import za.co.kgosix.learn.dto.CreateOrganisationRequest;
import za.co.kgosix.learn.dto.UpdateOrganisationRequest;
import za.co.kgosix.learn.entity.Organisation;
import za.co.kgosix.learn.service.OrganisationService;

import java.util.List;

@RestController
@RequestMapping("/api/organisations")
public class OrganisationController {

    private final OrganisationService organisationService;

    public OrganisationController(
            OrganisationService organisationService) {
        this.organisationService = organisationService;
    }

    @GetMapping
    public List<Organisation> getAllOrganisations() {
        return organisationService.getAllOrganisations();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Organisation createOrganisation(
            @Valid @RequestBody CreateOrganisationRequest request) {

        return organisationService.createOrganisation(request);
    }

    @PutMapping("/{id}")
    public Organisation updateOrganisation(
            @PathVariable Long id,
            @Valid @RequestBody UpdateOrganisationRequest request) {

        return organisationService.updateOrganisation(id, request);
    }
}

