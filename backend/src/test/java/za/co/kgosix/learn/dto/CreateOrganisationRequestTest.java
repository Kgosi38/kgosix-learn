
package za.co.kgosix.learn.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CreateOrganisationRequestTest {

    @Test
    void shouldRejectBlankNameAndInvalidEmail() {

        try (ValidatorFactory factory =
                     Validation.buildDefaultValidatorFactory()) {

            Validator validator = factory.getValidator();

            CreateOrganisationRequest request =
                    new CreateOrganisationRequest(
                            "",
                            "invalid-email"
                    );

            var violations = validator.validate(request);

            assertEquals(2, violations.size());
        }
    }
}
