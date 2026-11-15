
package za.co.kgosix.learn.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import za.co.kgosix.learn.dto.CreateUserRequest;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.repository.OrganisationRepository;
import za.co.kgosix.learn.repository.UserRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class UserServiceTest {

    private UserRepository userRepository;
    private OrganisationRepository organisationRepository;
    private PasswordEncoder passwordEncoder;
    private UserService userService;

    @BeforeEach
    void setUp() {

        userRepository = mock(UserRepository.class);
        organisationRepository = mock(OrganisationRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);

        userService = new UserService(
                userRepository,
                organisationRepository,
                passwordEncoder
        );
    }

    @Test
    void shouldHashPasswordBeforeSavingUser() {

        CreateUserRequest request = new CreateUserRequest(
                1L,
                "Test Intern",
                "intern@example.com",
                "SecurePassword123!",
                UserRole.INTERN
        );

        when(organisationRepository.existsById(1L))
                .thenReturn(true);

        when(userRepository.existsByEmailIgnoreCase(
                "intern@example.com"
        )).thenReturn(false);

        when(passwordEncoder.encode(
                "SecurePassword123!"
        )).thenReturn("hashed-password");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        User savedUser = userService.createUser(request);

        assertEquals(
                "hashed-password",
                savedUser.getPasswordHash()
        );

        verify(passwordEncoder).encode(
                "SecurePassword123!"
        );

        verify(userRepository).save(any(User.class));
    }

    @Test
    void shouldRejectDuplicateEmail() {

        CreateUserRequest request = new CreateUserRequest(
                1L,
                "Test Intern",
                "intern@example.com",
                "SecurePassword123!",
                UserRole.INTERN
        );

        when(organisationRepository.existsById(1L))
                .thenReturn(true);

        when(userRepository.existsByEmailIgnoreCase(
                "intern@example.com"
        )).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.createUser(request)
        );

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode()
        );

        assertEquals(
                "An account with this email already exists",
                exception.getReason()
        );

        verify(userRepository, never())
                .save(any(User.class));

        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void shouldNormaliseEmailAddress() {

        CreateUserRequest request = new CreateUserRequest(
                1L,
                "  Test Intern  ",
                "  INTERN@EXAMPLE.COM  ",
                "SecurePassword123!",
                UserRole.INTERN
        );

        when(organisationRepository.existsById(1L))
                .thenReturn(true);

        when(passwordEncoder.encode(any(String.class)))
                .thenReturn("hashed-password");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        userService.createUser(request);

        ArgumentCaptor<User> userCaptor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();

        assertEquals(
                "intern@example.com",
                savedUser.getEmail()
        );

        assertEquals(
                "Test Intern",
                savedUser.getFullName()
        );
    }

    @Test
    void shouldAllowPlatformAdminWithoutOrganisation() {

        CreateUserRequest request = new CreateUserRequest(
                null,
                "Platform Administrator",
                "admin@kgosix.example",
                "SecurePassword123!",
                UserRole.PLATFORM_ADMIN
        );

        when(passwordEncoder.encode(any(String.class)))
                .thenReturn("hashed-password");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        User savedUser = userService.createUser(request);

        assertNull(savedUser.getOrganisationId());

        assertEquals(
                UserRole.PLATFORM_ADMIN,
                savedUser.getRole()
        );

        verify(userRepository).save(any(User.class));
    }

    @Test
    void shouldRejectPlatformAdminWithOrganisation() {

        CreateUserRequest request = new CreateUserRequest(
                1L,
                "Platform Administrator",
                "admin@kgosix.example",
                "SecurePassword123!",
                UserRole.PLATFORM_ADMIN
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> userService.createUser(request)
        );

        verify(userRepository, never())
                .save(any(User.class));

        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void shouldRejectInternWithoutOrganisation() {

        CreateUserRequest request = new CreateUserRequest(
                null,
                "Test Intern",
                "intern@example.com",
                "SecurePassword123!",
                UserRole.INTERN
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> userService.createUser(request)
        );

        verify(userRepository, never())
                .save(any(User.class));

        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void shouldRejectNonexistentOrganisation() {

        CreateUserRequest request = new CreateUserRequest(
                999L,
                "Organisation Admin",
                "orgadmin@example.com",
                "SecurePassword123!",
                UserRole.ADMIN
        );

        when(organisationRepository.existsById(999L))
                .thenReturn(false);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> userService.createUser(request)
        );

        assertEquals(
                "The selected organisation does not exist",
                exception.getMessage()
        );

        verify(userRepository, never())
                .save(any(User.class));

        verifyNoInteractions(passwordEncoder);
    }
}
