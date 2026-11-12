
package za.co.kgosix.learn.dto;

import za.co.kgosix.learn.enums.UserRole;

public record CurrentUserResponse(
        Long id,
        Long organisationId,
        String fullName,
        String email,
        UserRole role
) {
}
