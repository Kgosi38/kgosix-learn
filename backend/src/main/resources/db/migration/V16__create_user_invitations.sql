CREATE TABLE user_invitations (

                                  id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

                                  organisation_id BIGINT NOT NULL,

                                  invited_by BIGINT NOT NULL,

                                  full_name VARCHAR(150) NOT NULL,

                                  email VARCHAR(255) NOT NULL,

                                  role VARCHAR(20) NOT NULL,

                                  status VARCHAR(20) NOT NULL DEFAULT 'PENDING',

                                  token_hash VARCHAR(64),

                                  expires_at TIMESTAMP WITH TIME ZONE NOT NULL,

                                  last_sent_at TIMESTAMP WITH TIME ZONE NOT NULL,

                                  accepted_at TIMESTAMP WITH TIME ZONE,

                                  revoked_at TIMESTAMP WITH TIME ZONE,

                                  revoked_by BIGINT,

                                  accepted_user_id BIGINT,

                                  created_at TIMESTAMP WITH TIME ZONE
                                      NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                  updated_at TIMESTAMP WITH TIME ZONE
                                      NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                  CONSTRAINT fk_invitation_organisation
                                      FOREIGN KEY (organisation_id)
                                          REFERENCES organisations(id),

                                  CONSTRAINT fk_invitation_invited_by
                                      FOREIGN KEY (invited_by)
                                          REFERENCES users(id),

                                  CONSTRAINT fk_invitation_revoked_by
                                      FOREIGN KEY (revoked_by)
                                          REFERENCES users(id),

                                  CONSTRAINT fk_invitation_accepted_user
                                      FOREIGN KEY (accepted_user_id)
                                          REFERENCES users(id),

                                  CONSTRAINT chk_invitation_role
                                      CHECK (role IN ('INTERN', 'SUPERVISOR')),

                                  CONSTRAINT chk_invitation_status
                                      CHECK (
                                          status IN (
                                                     'PENDING',
                                                     'ACCEPTED',
                                                     'REVOKED'
                                              )
                                          ),

                                  CONSTRAINT chk_invitation_email
                                      CHECK (
                                          length(btrim(email)) > 0
                                              AND email = lower(btrim(email))
                                          ),

                                  CONSTRAINT chk_invitation_full_name
                                      CHECK (length(btrim(full_name)) > 0),

                                  CONSTRAINT chk_invitation_token_format
                                      CHECK (
                                          token_hash IS NULL
                                              OR token_hash ~ '^[0-9a-f]{64}$'
),

    CONSTRAINT chk_invitation_expiration
        CHECK (expires_at > last_sent_at),

    CONSTRAINT chk_invitation_state
        CHECK (

            (
                status = 'PENDING'
                AND token_hash IS NOT NULL
                AND accepted_at IS NULL
                AND accepted_user_id IS NULL
                AND revoked_at IS NULL
                AND revoked_by IS NULL
            )

            OR

            (
                status = 'ACCEPTED'
                AND token_hash IS NULL
                AND accepted_at IS NOT NULL
                AND accepted_user_id IS NOT NULL
                AND revoked_at IS NULL
                AND revoked_by IS NULL
            )

            OR

            (
                status = 'REVOKED'
                AND token_hash IS NULL
                AND accepted_at IS NULL
                AND accepted_user_id IS NULL
                AND revoked_at IS NOT NULL
                AND revoked_by IS NOT NULL
            )
        ),

    CONSTRAINT uq_invitation_accepted_user
        UNIQUE (accepted_user_id)
);

CREATE UNIQUE INDEX uq_invitation_token_hash
    ON user_invitations (token_hash)
    WHERE token_hash IS NOT NULL;

CREATE UNIQUE INDEX uq_pending_organisation_invitation
    ON user_invitations (
                         organisation_id,
                         lower(email)
        )
    WHERE status = 'PENDING';

CREATE INDEX idx_invitation_organisation
    ON user_invitations (organisation_id);

CREATE INDEX idx_invitation_email
    ON user_invitations (lower(email));

CREATE INDEX idx_invitation_status_expiry
    ON user_invitations (status, expires_at);

CREATE INDEX idx_invitation_invited_by
    ON user_invitations (invited_by);