package za.co.kgosix.learn.dto;

import za.co.kgosix.learn.entity.UserInvitation;
import za.co.kgosix.learn.enums.UserRole;

import java.time.OffsetDateTime;

public record UserInvitationResponse(

        Long id,

        Long organisationId,

        Long invitedBy,

        String fullName,

        String email,

        UserRole role,

        String status,

        OffsetDateTime expiresAt,

        OffsetDateTime lastSentAt,

        OffsetDateTime acceptedAt,

        OffsetDateTime revokedAt,

        Long revokedBy,

        Long acceptedUserId,

        OffsetDateTime createdAt,

        OffsetDateTime updatedAt

) {

    public static UserInvitationResponse fromEntity(
            UserInvitation invitation
    ) {

        String displayStatus =
                invitation.isExpired(OffsetDateTime.now())
                        ? "EXPIRED"
                        : invitation.getStatus().name();

        return new UserInvitationResponse(

                invitation.getId(),

                invitation.getOrganisationId(),

                invitation.getInvitedBy(),

                invitation.getFullName(),

                invitation.getEmail(),

                invitation.getRole(),

                displayStatus,

                invitation.getExpiresAt(),

                invitation.getLastSentAt(),

                invitation.getAcceptedAt(),

                invitation.getRevokedAt(),

                invitation.getRevokedBy(),

                invitation.getAcceptedUserId(),

                invitation.getCreatedAt(),

                invitation.getUpdatedAt()
        );
    }
}