
package za.co.kgosix.learn.bootstrap;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import za.co.kgosix.learn.dto.CreateUserRequest;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.repository.UserRepository;
import za.co.kgosix.learn.service.UserService;

import java.util.Arrays;
import java.util.Locale;



@Component
@ConditionalOnProperty(
        name = "kgosix.bootstrap.platform-admin.enabled",
        havingValue = "true"
)
public class PlatformAdminBootstrap implements ApplicationRunner {

    private final UserService userService;
    private final UserRepository userRepository;
    private final Environment environment;

    public PlatformAdminBootstrap(
            UserService userService,
            UserRepository userRepository,
            Environment environment
    ) {
        this.userService = userService;
        this.userRepository = userRepository;
        this.environment = environment;
    }

    @Override
    public void run(ApplicationArguments args) {

        verifyDevelopmentEnvironment();

        String name = System.getenv("KGOSIX_ADMIN_NAME");
        String email = System.getenv("KGOSIX_ADMIN_EMAIL");
        String password = System.getenv("KGOSIX_ADMIN_PASSWORD");

        if (name == null || name.isBlank()
                || email == null || email.isBlank()
                || password == null || password.isBlank()) {

            throw new IllegalStateException(
                    "Administrator setup requires name, email and password environment variables"
            );
        }



        AdminPasswordValidator.validate(password);

        if (userRepository.existsByRole(UserRole.PLATFORM_ADMIN)) {
            throw new IllegalStateException(
                    "Platform administrator already exists. " +
                            "Initial administrator setup is disabled."
            );
        }

        String normalisedEmail =
                email.trim().toLowerCase(Locale.ROOT);





        if (userRepository.existsByEmailIgnoreCase(normalisedEmail)) {
            throw new IllegalStateException(
                    "An account with the administrator email already exists"
            );
        }

        CreateUserRequest request = new CreateUserRequest(
                null,
                name.trim(),
                normalisedEmail,
                password,
                UserRole.PLATFORM_ADMIN
        );

        userService.createUser(request);

        System.out.println(
                "Kgosix Learn platform administrator created successfully."
        );
    }

    private void verifyDevelopmentEnvironment() {

        boolean developmentProfileActive =
                Arrays.asList(environment.getActiveProfiles())
                        .contains("dev");

        if (!developmentProfileActive) {
            throw new IllegalStateException(
                    "Administrator setup requires the dev profile"
            );
        }

        String authorised = System.getenv(
                "KGOSIX_ALLOW_LOCAL_ADMIN_BOOTSTRAP"
        );

        if (!"true".equals(authorised)) {
            throw new IllegalStateException(
                    "Administrator setup is not explicitly authorised"
            );
        }
    }
}
