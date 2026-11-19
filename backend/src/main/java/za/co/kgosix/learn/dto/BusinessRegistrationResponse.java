package za.co.kgosix.learn.dto;

import za.co.kgosix.learn.entity.BusinessRegistration;
import za.co.kgosix.learn.enums.BusinessRegistrationStatus;

import java.time.OffsetDateTime;

public record BusinessRegistrationResponse(

        Long id,
        String organisationName,
        String registrationNumber,
        String industry,
        String contactNumber,
        Integer estimatedInterns,
        String representativeName,
        String email,
        BusinessRegistrationStatus status,
        OffsetDateTime emailVerifiedAt,
        Long organisationId,
        Long reviewedBy,
        OffsetDateTime reviewedAt,
        String rejectionReason,
        String termsVersion,
        OffsetDateTime termsAcceptedAt,
        String privacyPolicyVersion,
        OffsetDateTime privacyAcknowledgedAt,
        boolean representativeAuthorised,
        OffsetDateTime activatedAt,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt

) {

    public static BusinessRegistrationResponse fromEntity(
            BusinessRegistration registration
    ) {

        return new BusinessRegistrationResponse(
                registration.getId(),
                registration.getOrganisationName(),
                registration.getRegistrationNumber(),
                registration.getIndustry(),
                registration.getContactNumber(),
                registration.getEstimatedInterns(),
                registration.getRepresentativeName(),
                registration.getEmail(),
                registration.getStatus(),
                registration.getEmailVerifiedAt(),
                registration.getOrganisationId(),
                registration.getReviewedBy(),
                registration.getReviewedAt(),
                registration.getRejectionReason(),
                registration.getTermsVersion(),
                registration.getTermsAcceptedAt(),
                registration.getPrivacyPolicyVersion(),
                registration.getPrivacyAcknowledgedAt(),
                registration.isRepresentativeAuthorised(),
                registration.getActivatedAt(),
                registration.getCreatedAt(),
                registration.getUpdatedAt()
        );
    }
}