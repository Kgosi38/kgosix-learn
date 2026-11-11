
package za.co.kgosix.learn.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import za.co.kgosix.learn.entity.Organisation;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.UserRole;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class UserRepositoryIntegrationTest {

    @Autowired
    private DataSource dataSource;

    @Autowired
    private OrganisationRepository organisationRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void shouldConnectToDedicatedTestDatabase() throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            assertEquals(
                    "kgosix_learn_test",
                    connection.getCatalog()
            );
        }
    }

    @Test
    void shouldReturnOnlyUsersFromRequestedOrganisation()
            throws Exception {

        // Verify the database before writing test data
        try (Connection connection = dataSource.getConnection()) {
            assertEquals(
                    "kgosix_learn_test",
                    connection.getCatalog()
            );
        }

        // Create Company A
        Organisation companyA = new Organisation();
        companyA.setName("Company A");
        companyA.setContactEmail("company-a@example.com");
        companyA = organisationRepository.save(companyA);

        // Create Company B
        Organisation companyB = new Organisation();
        companyB.setName("Company B");
        companyB.setContactEmail("company-b@example.com");
        companyB = organisationRepository.save(companyB);

        // Create users for Company A
        User thabo = new User(
                companyA.getId(),
                "Thabo",
                "thabo-test@example.com",
                "test-hash",
                UserRole.INTERN
        );

        User lerato = new User(
                companyA.getId(),
                "Lerato",
                "lerato-test@example.com",
                "test-hash",
                UserRole.INTERN
        );

        // Create a user for Company B
        User naledi = new User(
                companyB.getId(),
                "Naledi",
                "naledi-test@example.com",
                "test-hash",
                UserRole.INTERN
        );

        userRepository.saveAll(List.of(thabo, lerato, naledi));

        // Query only Company A's users
        List<User> companyAUsers =
                userRepository.findByOrganisationId(companyA.getId());

        // Verify the results
        assertEquals(2, companyAUsers.size());


        Long companyAId = companyA.getId();

        assertTrue(companyAUsers.stream()
                .allMatch(user ->
                        user.getOrganisationId().equals(companyAId)
                ));


        assertTrue(companyAUsers.stream()
                .anyMatch(user ->
                        user.getEmail().equals("thabo-test@example.com")
                ));

        assertTrue(companyAUsers.stream()
                .anyMatch(user ->
                        user.getEmail().equals("lerato-test@example.com")
                ));

        assertFalse(companyAUsers.stream()
                .anyMatch(user ->
                        user.getEmail().equals("naledi-test@example.com")
                ));
    }
}
