
package za.co.kgosix.learn.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ActiveProfiles("test")
class TestDatabaseConfigurationTest {

    @Value("${spring.datasource.url}")
    private String databaseUrl;

    @Test
    void shouldUseDedicatedTestDatabase() {
        assertEquals(
                "jdbc:postgresql://localhost:5432/kgosix_learn_test",
                databaseUrl
        );
    }
}
