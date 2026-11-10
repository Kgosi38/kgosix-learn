
CREATE TABLE organisations (
                               id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                               name VARCHAR(150) NOT NULL,
                               contact_email VARCHAR(255) NOT NULL,
                               created_at TIMESTAMP WITH TIME ZONE NOT NULL
                                   DEFAULT CURRENT_TIMESTAMP
);
