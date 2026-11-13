
package za.co.kgosix.learn.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import za.co.kgosix.learn.dto.CreateUserRequest;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.repository.OrganisationRepository;
import za.co.kgosix.learn.repository.UserRepository;

import java.util.Locale;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final OrganisationRepository organisationRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository userRepository,
            OrganisationRepository organisationRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.organisationRepository = organisationRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User createUser(CreateUserRequest request) {

        validateOrganisationAndRole(request);

        String email = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException(
                    "An account with this email already exists"
            );
        }

        String fullName = request.fullName().trim();

        String hashedPassword =
                passwordEncoder.encode(request.password());

        User user = new User(
                request.organisationId(),
                fullName,
                email,
                hashedPassword,
                request.role()
        );

        return userRepository.save(user);
    }

    private void validateOrganisationAndRole(
            CreateUserRequest request
    ) {

        if (request.role() == null) {
            throw new IllegalArgumentException(
                    "User role is required"
            );
        }

        if (request.role() == UserRole.PLATFORM_ADMIN) {

            if (request.organisationId() != null) {
                throw new IllegalArgumentException(
                        "Platform administrators cannot belong to an organisation"
                );
            }

        } else {

            if (request.organisationId() == null) {
                throw new IllegalArgumentException(
                        "Organisation is required for this role"
                );
            }

            if (!organisationRepository.existsById(
                    request.organisationId()
            )) {
                throw new IllegalArgumentException(
                        "The selected organisation does not exist"
                );
            }
        }
    }
}
