
package za.co.kgosix.learn.bootstrap;

import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.mock.env.MockEnvironment;

import za.co.kgosix.learn.repository.UserRepository;
import za.co.kgosix.learn.service.UserService;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PlatformAdminBootstrapSecurityTest {

    @Test
    void shouldRejectBootstrapWithoutDevProfile() {

        UserService userService = mock(UserService.class);
        UserRepository userRepository = mock(UserRepository.class);

        MockEnvironment environment = new MockEnvironment();

        PlatformAdminBootstrap bootstrap =
                new PlatformAdminBootstrap(
                        userService,
                        userRepository,
                        environment
                );

        IllegalStateException exception =
                assertThrows(
                        IllegalStateException.class,
                        () -> bootstrap.run(
                                new DefaultApplicationArguments(
                                        new String[0]
                                )
                        )
                );

        assertEquals(
                "Administrator setup requires the dev profile",
                exception.getMessage()
        );

        verifyNoInteractions(
                userService,
                userRepository
        );
    }

    @Test
    void shouldRejectBootstrapWithProductionProfile() {

        UserService userService = mock(UserService.class);
        UserRepository userRepository = mock(UserRepository.class);

        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("prod");

        PlatformAdminBootstrap bootstrap =
                new PlatformAdminBootstrap(
                        userService,
                        userRepository,
                        environment
                );

        IllegalStateException exception =
                assertThrows(
                        IllegalStateException.class,
                        () -> bootstrap.run(
                                new DefaultApplicationArguments(
                                        new String[0]
                                )
                        )
                );

        assertEquals(
                "Administrator setup requires the dev profile",
                exception.getMessage()
        );

        verifyNoInteractions(
                userService,
                userRepository
        );
    }

    @Test
    void shouldRejectBootstrapWithoutAuthorisation() {

        UserService userService = mock(UserService.class);
        UserRepository userRepository = mock(UserRepository.class);

        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("dev");

        PlatformAdminBootstrap bootstrap =
                new PlatformAdminBootstrap(
                        userService,
                        userRepository,
                        environment
                );

        String authorisation = System.getenv(
                "KGOSIX_ALLOW_LOCAL_ADMIN_BOOTSTRAP"
        );

        if ("true".equals(authorisation)) {
            fail(
                    "Remove the bootstrap authorisation flag before running this test"
            );
        }

        IllegalStateException exception =
                assertThrows(
                        IllegalStateException.class,
                        () -> bootstrap.run(
                                new DefaultApplicationArguments(
                                        new String[0]
                                )
                        )
                );

        assertEquals(
                "Administrator setup is not explicitly authorised",
                exception.getMessage()
        );

        verifyNoInteractions(
                userService,
                userRepository
        );
    }

}
