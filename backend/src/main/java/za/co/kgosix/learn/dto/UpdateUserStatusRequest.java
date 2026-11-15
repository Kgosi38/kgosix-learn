
package za.co.kgosix.learn.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateUserStatusRequest(

        @NotNull(message = "Account status is required")
        Boolean enabled

) {
}
