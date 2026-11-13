
package za.co.kgosix.learn.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import za.co.kgosix.learn.dto.CreateOrganisationRequest;
import za.co.kgosix.learn.dto.UpdateOrganisationRequest;
import za.co.kgosix.learn.entity.Organisation;
import za.co.kgosix.learn.repository.OrganisationRepository;

import java.util.List;

@Service
public class OrganisationService {

    private final OrganisationRepository organisationRepository;

    public OrganisationService(
            OrganisationRepository organisationRepository) {
        this.organisationRepository = organisationRepository;
    }

    @Transactional(readOnly = true)
    public List<Organisation> getAllOrganisations() {
        return organisationRepository.findAll();
    }

    @Transactional
    public Organisation createOrganisation(
            CreateOrganisationRequest request) {

        Organisation organisation = new Organisation();

        organisation.setName(request.name().trim());
        organisation.setContactEmail(
                request.contactEmail().trim()
        );

        return organisationRepository.save(organisation);
    }

    @Transactional
    public Organisation updateOrganisation(
            Long organisationId,
            UpdateOrganisationRequest request) {

        Organisation organisation = organisationRepository
                .findById(organisationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Organisation not found"
                ));

        organisation.setName(request.name().trim());
        organisation.setContactEmail(
                request.contactEmail().trim()
        );

        return organisationRepository.save(organisation);
    }
}

