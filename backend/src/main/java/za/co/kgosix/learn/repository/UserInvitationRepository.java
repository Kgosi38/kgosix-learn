package za.co.kgosix.learn.repository;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import za.co.kgosix.learn.entity.UserInvitation;
import za.co.kgosix.learn.enums.InvitationStatus;

import java.util.List;
import java.util.Optional;

public interface UserInvitationRepository
        extends JpaRepository<UserInvitation, Long> {

    List<UserInvitation>
    findByOrganisationIdOrderByCreatedAtDesc(
            Long organisationId
    );

    boolean existsByOrganisationIdAndEmailIgnoreCaseAndStatus(
            Long organisationId,
            String email,
            InvitationStatus status
    );

    Optional<UserInvitation> findByIdAndOrganisationId(
            Long id,
            Long organisationId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT invitation
            FROM UserInvitation invitation
            WHERE invitation.tokenHash = :tokenHash
            """)
    Optional<UserInvitation> findByTokenHashForUpdate(
            @Param("tokenHash") String tokenHash
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT invitation
            FROM UserInvitation invitation
            WHERE invitation.id = :id
            AND invitation.organisationId = :organisationId
            """)
    Optional<UserInvitation> findByIdAndOrganisationIdForUpdate(
            @Param("id") Long id,
            @Param("organisationId") Long organisationId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT invitation
            FROM UserInvitation invitation
            WHERE invitation.organisationId = :organisationId
            AND LOWER(invitation.email) = LOWER(:email)
            AND invitation.status = :status
            """)
    Optional<UserInvitation> findByEmailAndStatusForUpdate(
            @Param("organisationId") Long organisationId,
            @Param("email") String email,
            @Param("status") InvitationStatus status
    );
}