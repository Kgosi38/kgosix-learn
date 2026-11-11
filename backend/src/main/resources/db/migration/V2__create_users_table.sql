
CREATE TABLE users (
                       id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

                       organisation_id BIGINT NOT NULL,

                       full_name VARCHAR(150) NOT NULL,

                       email VARCHAR(255) NOT NULL,

                       password_hash VARCHAR(255) NOT NULL,

                       role VARCHAR(20) NOT NULL,

                       enabled BOOLEAN NOT NULL DEFAULT TRUE,

                       created_at TIMESTAMP WITH TIME ZONE NOT NULL
                                                DEFAULT CURRENT_TIMESTAMP,

                       CONSTRAINT fk_users_organisation
                           FOREIGN KEY (organisation_id)
                               REFERENCES organisations(id),

                       CONSTRAINT uq_users_email
                           UNIQUE (email),

                       CONSTRAINT chk_users_role
                           CHECK (role IN ('ADMIN', 'SUPERVISOR', 'INTERN'))
);

CREATE INDEX idx_users_organisation_id
    ON users(organisation_id);
