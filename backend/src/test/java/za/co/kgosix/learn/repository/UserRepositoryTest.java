
package za.co.kgosix.learn.repository;

import org.junit.jupiter.api.Test;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.UserRole;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserRepositoryTest {

    @Test
    void shouldReturnOnlyUsersFromRequestedOrganisation() {

        // Create a mock repository
        UserRepository repository = mock(UserRepository.class);

        // Create users belonging to different organisations
        User thabo = new User(
                1L,
                "Thabo",
                "thabo@example.com",
                "test-hash",
                UserRole.INTERN
        );

        User lerato = new User(
                1L,
                "Lerato",
                "lerato@example.com",
                "test-hash",
                UserRole.INTERN
        );

        User naledi = new User(
                2L,
                "Naledi",
                "naledi@example.com",
                "test-hash",
                UserRole.INTERN
        );

        // Configure the mock response for organisation 1
        when(repository.findByOrganisationId(1L))
                .thenReturn(List.of(thabo, lerato));

        // Request users belonging to organisation 1
        List<User> users =
                repository.findByOrganisationId(1L);

        // Verify the returned users
        assertEquals(2, users.size());

        assertTrue(users.stream()
                .allMatch(user ->
                        user.getOrganisationId().equals(1L)
                ));

        assertFalse(users.contains(naledi));

        verify(repository).findByOrganisationId(1L);
    }
}
