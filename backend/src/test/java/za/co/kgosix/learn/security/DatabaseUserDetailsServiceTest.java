
package za.co.kgosix.learn.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.repository.UserRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DatabaseUserDetailsServiceTest {

    private UserRepository userRepository;
    private DatabaseUserDetailsService userDetailsService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);

        userDetailsService =
                new DatabaseUserDetailsService(userRepository);
    }

    @Test
    void shouldLoadUserByEmail() {

        User user = new User(
                1L,
                "Test Intern",
                "intern@example.com",
                "hashed-password",
                UserRole.INTERN
        );

        when(userRepository.findByEmailIgnoreCase(
                "intern@example.com"
        )).thenReturn(Optional.of(user));

        UserDetails result =
                userDetailsService.loadUserByUsername(
                        "intern@example.com"
                );

        assertEquals(
                "intern@example.com",
                result.getUsername()
        );

        assertEquals(
                "hashed-password",
                result.getPassword()
        );

        assertTrue(
                result.getAuthorities().stream()
                        .anyMatch(authority ->
                                authority.getAuthority()
                                        .equals("ROLE_INTERN"))
        );

        assertTrue(result.isEnabled());
    }

    @Test
    void shouldNormaliseEmailBeforeLookup() {

        User user = new User(
                1L,
                "Test Intern",
                "intern@example.com",
                "hashed-password",
                UserRole.INTERN
        );

        when(userRepository.findByEmailIgnoreCase(
                "intern@example.com"
        )).thenReturn(Optional.of(user));

        userDetailsService.loadUserByUsername(
                "  INTERN@EXAMPLE.COM  "
        );

        verify(userRepository).findByEmailIgnoreCase(
                "intern@example.com"
        );
    }

    @Test
    void shouldRejectUnknownUser() {

        when(userRepository.findByEmailIgnoreCase(
                "missing@example.com"
        )).thenReturn(Optional.empty());

        assertThrows(
                UsernameNotFoundException.class,
                () -> userDetailsService.loadUserByUsername(
                        "missing@example.com"
                )
        );
    }

    @Test
    void shouldMarkDisabledAccountAsDisabled() {

        User user = new User(
                1L,
                "Disabled Intern",
                "disabled@example.com",
                "hashed-password",
                UserRole.INTERN
        );

        user.setEnabled(false);

        when(userRepository.findByEmailIgnoreCase(
                "disabled@example.com"
        )).thenReturn(Optional.of(user));

        UserDetails result =
                userDetailsService.loadUserByUsername(
                        "disabled@example.com"
                );

        assertFalse(result.isEnabled());
    }
}
