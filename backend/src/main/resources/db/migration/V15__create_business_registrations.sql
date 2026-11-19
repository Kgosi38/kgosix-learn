CREATE TABLE business_registrations (
                                        id BIGSERIAL PRIMARY KEY,

                                        organisation_name VARCHAR(150) NOT NULL,
                                        registration_number VARCHAR(50) NOT NULL,
                                        industry VARCHAR(100) NOT NULL,
                                        contact_number VARCHAR(30) NOT NULL,
                                        estimated_interns INTEGER NOT NULL,

                                        representative_name VARCHAR(150) NOT NULL,
                                        email VARCHAR(255) NOT NULL,

                                        status VARCHAR(30) NOT NULL
                                                                        DEFAULT 'PENDING_VERIFICATION',

                                        email_verified_at TIMESTAMPTZ,

                                        verification_token_hash VARCHAR(64),
                                        verification_expires_at TIMESTAMPTZ,

                                        activation_token_hash VARCHAR(64),
                                        activation_expires_at TIMESTAMPTZ,
                                        activated_at TIMESTAMPTZ,

                                        terms_version VARCHAR(30) NOT NULL,
                                        terms_accepted_at TIMESTAMPTZ NOT NULL,

                                        privacy_policy_version VARCHAR(30) NOT NULL,
                                        privacy_acknowledged_at TIMESTAMPTZ NOT NULL,

                                        representative_authorised BOOLEAN NOT NULL,

                                        organisation_id BIGINT
                                            REFERENCES organisations(id),

                                        reviewed_by BIGINT
                                            REFERENCES users(id),

                                        reviewed_at TIMESTAMPTZ,
                                        rejection_reason VARCHAR(500),

                                        created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                        updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                        CONSTRAINT chk_business_registration_status
                                            CHECK (
                                                status IN (
                                                           'PENDING_VERIFICATION',
                                                           'PENDING_APPROVAL',
                                                           'APPROVED',
                                                           'REJECTED',
                                                           'ACTIVATED'
                                                    )
                                                ),

                                        CONSTRAINT chk_business_estimated_interns
                                            CHECK (estimated_interns BETWEEN 0 AND 100000),

                                        CONSTRAINT chk_business_authorised
                                            CHECK (representative_authorised = TRUE),

                                        CONSTRAINT uq_business_registration_number
                                            UNIQUE (registration_number),

                                        CONSTRAINT uq_business_registration_organisation
                                            UNIQUE (organisation_id)
);

CREATE UNIQUE INDEX uq_business_registration_email
    ON business_registrations (LOWER(email));

CREATE UNIQUE INDEX uq_business_verification_token
    ON business_registrations (verification_token_hash)
    WHERE verification_token_hash IS NOT NULL;

CREATE UNIQUE INDEX uq_business_activation_token
    ON business_registrations (activation_token_hash)
    WHERE activation_token_hash IS NOT NULL;

CREATE INDEX idx_business_registration_status
    ON business_registrations (status);

CREATE INDEX idx_business_registration_created_at
    ON business_registrations (created_at);