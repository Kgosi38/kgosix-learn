
package za.co.kgosix.learn.dto;

import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.UserRole;

public record AssignableUserResponse(
        Long id,
        String fullName,
        UserRole role
) {

    public static AssignableUserResponse fromUser(User user) {
        return new AssignableUserResponse(
                user.getId(),
                user.getFullName(),
                user.getRole()
        );
    }
}
