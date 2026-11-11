
package za.co.kgosix.learn.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.repository.UserRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PasswordAuthenticationTest {

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private ProviderManager authenticationManager;

    @BeforeEach
    void setUp() {

        userRepository = mock(UserRepository.class);
        passwordEncoder = new BCryptPasswordEncoder(12);

        DatabaseUserDetailsService userDetailsService =
                new DatabaseUserDetailsService(userRepository);

        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider(userDetailsService);

        provider.setPasswordEncoder(passwordEncoder);

        authenticationManager = new ProviderManager(provider);
    }

    private void prepareUser(boolean enabled) {

        User user = new User(
                1L,
                "Test Intern",
                "intern@example.com",
                passwordEncoder.encode("SecurePassword123!"),
                UserRole.INTERN
        );

        user.setEnabled(enabled);

        when(userRepository.findByEmailIgnoreCase(
                "intern@example.com"
        )).thenReturn(Optional.of(user));
    }

    @Test
    void shouldAuthenticateCorrectPassword() {

        prepareUser(true);

        Authentication result = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        "intern@example.com",
                        "SecurePassword123!"
                )
        );

        assertTrue(result.isAuthenticated());

        assertEquals(
                "intern@example.com",
                result.getName()
        );

        assertTrue(
                result.getAuthorities().stream()
                        .anyMatch(authority ->
                                authority.getAuthority()
                                        .equals("ROLE_INTERN"))
        );
    }

    @Test
    void shouldRejectIncorrectPassword() {

        prepareUser(true);

        assertThrows(
                BadCredentialsException.class,
                () -> authenticationManager.authenticate(
                        new UsernamePasswordAuthenticationToken(
                                "intern@example.com",
                                "WrongPassword123!"
                        )
                )
        );
    }

    @Test
    void shouldRejectDisabledAccount() {

        prepareUser(false);

        assertThrows(
                DisabledException.class,
                () -> authenticationManager.authenticate(
                        new UsernamePasswordAuthenticationToken(
                                "intern@example.com",
                                "SecurePassword123!"
                        )
                )
        );
    }
}
