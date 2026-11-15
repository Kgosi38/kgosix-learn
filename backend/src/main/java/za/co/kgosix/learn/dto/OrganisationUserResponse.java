
package za.co.kgosix.learn.dto;

import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.UserRole;

import java.time.OffsetDateTime;

public record OrganisationUserResponse(
        Long id,
        String fullName,
        String email,
        UserRole role,
        boolean enabled,
        OffsetDateTime createdAt
) {

    public static OrganisationUserResponse fromUser(User user) {
        return new OrganisationUserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.isEnabled(),
                user.getCreatedAt()
        );
    }
}
