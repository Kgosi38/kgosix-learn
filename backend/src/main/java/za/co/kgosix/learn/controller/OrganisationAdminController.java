
package za.co.kgosix.learn.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import za.co.kgosix.learn.dto.CreateOrganisationAdminRequest;
import za.co.kgosix.learn.dto.CreateUserRequest;
import za.co.kgosix.learn.dto.OrganisationAdminResponse;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.service.UserService;

@RestController
@RequestMapping("/api/organisation-admins")
public class OrganisationAdminController {

    private final UserService userService;

    public OrganisationAdminController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrganisationAdminResponse createOrganisationAdmin(
            @Valid @RequestBody CreateOrganisationAdminRequest request
    ) {

        CreateUserRequest createUserRequest = new CreateUserRequest(
                request.organisationId(),
                request.fullName(),
                request.email(),
                request.password(),
                UserRole.ADMIN
        );

        User createdUser = userService.createUser(createUserRequest);

        return OrganisationAdminResponse.fromUser(createdUser);
    }
}
