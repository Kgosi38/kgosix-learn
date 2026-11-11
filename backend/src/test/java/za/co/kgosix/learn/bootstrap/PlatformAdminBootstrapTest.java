
package za.co.kgosix.learn.bootstrap;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import static org.junit.jupiter.api.Assertions.*;


class PlatformAdminBootstrapTest {

    private final ApplicationContextRunner contextRunner =
            new ApplicationContextRunner()
                    .withConfiguration(
                            AutoConfigurations.of()
                    )
                    .withUserConfiguration(TestConfiguration.class);

    @Configuration
    @Import(PlatformAdminBootstrap.class)
    static class TestConfiguration {
    }

    @Test
    void shouldNotCreateBootstrapWhenDisabled() {

        contextRunner.run(context -> {

            assertNull(
                    context.getBeanProvider(
                            PlatformAdminBootstrap.class
                    ).getIfAvailable()
            );
        });
    }

    @Test
    void shouldNotCreateBootstrapWhenExplicitlyDisabled() {

        contextRunner
                .withPropertyValues(
                        "kgosix.bootstrap.platform-admin.enabled=false"
                )
                .run(context -> {

                    assertNull(
                            context.getBeanProvider(
                                    PlatformAdminBootstrap.class
                            ).getIfAvailable()
                    );
                });
    }
}
