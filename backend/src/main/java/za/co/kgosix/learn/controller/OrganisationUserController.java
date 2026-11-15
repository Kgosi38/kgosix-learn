
package za.co.kgosix.learn.controller;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import za.co.kgosix.learn.dto.AssignableUserResponse;
import za.co.kgosix.learn.dto.CreateUserRequest;
import za.co.kgosix.learn.dto.OrganisationUserResponse;
import za.co.kgosix.learn.dto.UpdateOrganisationUserRequest;
import za.co.kgosix.learn.dto.UpdateUserStatusRequest;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.service.UserService;

import java.util.List;

@RestController
@RequestMapping("/api/organisation/users")
public class OrganisationUserController {

    private final UserService userService;

    public OrganisationUserController(
            UserService userService
    ) {
        this.userService = userService;
    }

    // =========================================================
    // LIST ALL ORGANISATION INTERNS AND SUPERVISORS
    // =========================================================

    @GetMapping
    public List<OrganisationUserResponse> getOrganisationUsers() {
        return userService.getOrganisationUsers();
    }

    // =========================================================
    // LIST ASSIGNABLE INTERNS AND SUPERVISORS
    // =========================================================

    @GetMapping("/assignable")
    public List<AssignableUserResponse> getAssignableUsers() {
        return userService.getAssignableUsers();
    }

    // =========================================================
    // GET INDIVIDUAL ORGANISATION USER
    // =========================================================

    @GetMapping("/{userId}")
    public OrganisationUserResponse getOrganisationUser(
            @PathVariable Long userId
    ) {
        return userService.getOrganisationUser(userId);
    }

    // =========================================================
    // REGISTER AN INTERN OR SUPERVISOR
    // =========================================================

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AssignableUserResponse createOrganisationUser(
            @Valid @RequestBody CreateUserRequest request
    ) {
        User createdUser = userService.createOrganisationUser(request);

        return AssignableUserResponse.fromUser(createdUser);
    }

    // =========================================================
    // UPDATE ORGANISATION USER DETAILS
    // =========================================================

    @PutMapping("/{userId}")
    public OrganisationUserResponse updateOrganisationUser(
            @PathVariable Long userId,
            @Valid @RequestBody UpdateOrganisationUserRequest request
    ) {
        return userService.updateOrganisationUser(userId, request);
    }

    // =========================================================
    // ACTIVATE OR DEACTIVATE ORGANISATION USER
    // =========================================================

    @PatchMapping("/{userId}/status")
    public OrganisationUserResponse updateOrganisationUserStatus(
            @PathVariable Long userId,
            @Valid @RequestBody UpdateUserStatusRequest request
    ) {
        return userService.updateOrganisationUserStatus(
                userId,
                request
        );
    }
}
