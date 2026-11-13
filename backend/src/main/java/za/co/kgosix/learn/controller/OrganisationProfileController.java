
package za.co.kgosix.learn.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import za.co.kgosix.learn.entity.Organisation;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.repository.OrganisationRepository;
import za.co.kgosix.learn.repository.UserRepository;

@RestController
@RequestMapping("/api/organisation")
public class OrganisationProfileController {

    private final OrganisationRepository organisationRepository;
    private final UserRepository userRepository;

    public OrganisationProfileController(
            OrganisationRepository organisationRepository,
            UserRepository userRepository
    ) {
        this.organisationRepository = organisationRepository;
        this.userRepository = userRepository;
    }

    @GetMapping("/me")
    public Organisation getMyOrganisation(
            Authentication authentication
    ) {
        if (authentication == null ||
                !authentication.isAuthenticated()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required"
            );
        }

        User user = userRepository
                .findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Authenticated user not found"
                ));

        if (!user.isEnabled()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Account is disabled"
            );
        }

        Long organisationId = user.getOrganisationId();

        if (organisationId == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No organisation is assigned to this account"
            );
        }

        return organisationRepository
                .findById(organisationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Organisation not found"
                ));
    }
}
