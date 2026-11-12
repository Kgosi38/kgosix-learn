
ALTER TABLE internships
    ADD COLUMN required_hours NUMERIC(10, 2);

ALTER TABLE internships
    ADD CONSTRAINT chk_internships_required_hours
        CHECK (
            required_hours IS NULL
                OR required_hours > 0
            );
