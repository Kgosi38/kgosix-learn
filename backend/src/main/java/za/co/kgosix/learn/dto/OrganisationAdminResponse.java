
package za.co.kgosix.learn.dto;

import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.UserRole;

public record OrganisationAdminResponse(
        Long id,
        Long organisationId,
        String fullName,
        String email,
        UserRole role,
        boolean enabled
) {

    public static OrganisationAdminResponse fromUser(User user) {
        return new OrganisationAdminResponse(
                user.getId(),
                user.getOrganisationId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.isEnabled()
        );
    }
}
