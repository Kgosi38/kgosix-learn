package za.co.kgosix.learn.entity;

import jakarta.persistence.*;
import za.co.kgosix.learn.enums.InvitationStatus;
import za.co.kgosix.learn.enums.UserRole;

import java.time.OffsetDateTime;

@Entity
@Table(name = "user_invitations")
public class UserInvitation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "organisation_id", nullable = false)
    private Long organisationId;

    @Column(name = "invited_by", nullable = false)
    private Long invitedBy;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(nullable = false, length = 255)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserRole role;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InvitationStatus status = InvitationStatus.PENDING;

    @Column(name = "token_hash", length = 64)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private OffsetDateTime expiresAt;

    @Column(name = "last_sent_at", nullable = false)
    private OffsetDateTime lastSentAt;

    @Column(name = "accepted_at")
    private OffsetDateTime acceptedAt;

    @Column(name = "revoked_at")
    private OffsetDateTime revokedAt;

    @Column(name = "revoked_by")
    private Long revokedBy;

    @Column(name = "accepted_user_id")
    private Long acceptedUserId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    protected UserInvitation() {
    }

    public UserInvitation(
            Long organisationId,
            Long invitedBy,
            String fullName,
            String email,
            UserRole role,
            String tokenHash,
            OffsetDateTime expiresAt,
            OffsetDateTime lastSentAt
    ) {
        this.organisationId = organisationId;
        this.invitedBy = invitedBy;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
        this.lastSentAt = lastSentAt;
        this.status = InvitationStatus.PENDING;
    }

    @PrePersist
    protected void onCreate() {
        OffsetDateTime now = OffsetDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = OffsetDateTime.now();
    }

    public boolean isExpired(OffsetDateTime now) {
        return status == InvitationStatus.PENDING
                && !expiresAt.isAfter(now);
    }

    public boolean canBeAccepted(OffsetDateTime now) {
        return status == InvitationStatus.PENDING
                && tokenHash != null
                && expiresAt.isAfter(now);
    }

    public void markAccepted(
            Long userId,
            OffsetDateTime now
    ) {
        if (!canBeAccepted(now)) {
            throw new IllegalStateException(
                    "Invitation cannot be accepted"
            );
        }

        if (userId == null) {
            throw new IllegalArgumentException(
                    "Accepted user ID is required"
            );
        }

        this.status = InvitationStatus.ACCEPTED;
        this.acceptedAt = now;
        this.acceptedUserId = userId;
        this.tokenHash = null;
    }

    public void revoke(
            Long administratorId,
            OffsetDateTime now
    ) {
        if (status != InvitationStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending invitations can be revoked"
            );
        }

        if (administratorId == null) {
            throw new IllegalArgumentException(
                    "Administrator ID is required"
            );
        }

        this.status = InvitationStatus.REVOKED;
        this.revokedAt = now;
        this.revokedBy = administratorId;
        this.tokenHash = null;
    }

    public void renew(
            String newTokenHash,
            OffsetDateTime newExpiry,
            OffsetDateTime now
    ) {
        if (status != InvitationStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending invitations can be renewed"
            );
        }

        if (newTokenHash == null ||
                !newTokenHash.matches("^[0-9a-f]{64}$")) {
            throw new IllegalArgumentException(
                    "Invalid invitation token hash"
            );
        }

        if (newExpiry == null ||
                !newExpiry.isAfter(now)) {
            throw new IllegalArgumentException(
                    "Invalid invitation expiration"
            );
        }

        this.tokenHash = newTokenHash;
        this.expiresAt = newExpiry;
        this.lastSentAt = now;
    }

    public Long getId() {
        return id;
    }

    public Long getOrganisationId() {
        return organisationId;
    }

    public Long getInvitedBy() {
        return invitedBy;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public UserRole getRole() {
        return role;
    }

    public InvitationStatus getStatus() {
        return status;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public OffsetDateTime getExpiresAt() {
        return expiresAt;
    }

    public OffsetDateTime getLastSentAt() {
        return lastSentAt;
    }

    public OffsetDateTime getAcceptedAt() {
        return acceptedAt;
    }

    public OffsetDateTime getRevokedAt() {
        return revokedAt;
    }

    public Long getRevokedBy() {
        return revokedBy;
    }

    public Long getAcceptedUserId() {
        return acceptedUserId;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }
}