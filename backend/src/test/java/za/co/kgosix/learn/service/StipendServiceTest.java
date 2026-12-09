package za.co.kgosix.learn.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import za.co.kgosix.learn.dto.CreateStipendAgreementRequest;
import za.co.kgosix.learn.entity.Internship;
import za.co.kgosix.learn.entity.StipendAgreement;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.repository.InternshipRepository;
import za.co.kgosix.learn.repository.StipendAgreementRepository;
import za.co.kgosix.learn.repository.StipendPaymentRepository;
import za.co.kgosix.learn.repository.UserRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class StipendServiceTest {

    private UserRepository users;
    private InternshipRepository internships;
    private StipendAgreementRepository agreements;
    private StipendPaymentRepository payments;
    private StipendService service;
    private User administrator;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        internships = mock(InternshipRepository.class);
        agreements = mock(StipendAgreementRepository.class);
        payments = mock(StipendPaymentRepository.class);
        service = new StipendService(users, internships, agreements, payments);

        administrator = mock(User.class);
        when(administrator.getId()).thenReturn(5L);
        when(administrator.getRole()).thenReturn(UserRole.ADMIN);
        when(administrator.getOrganisationId()).thenReturn(1L);
        when(users.findByEmailIgnoreCase("admin@example.com"))
                .thenReturn(Optional.of(administrator));

        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        "admin@example.com",
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))
                )
        );
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldCreateOrganisationScopedZarStipendAgreement() {
        Internship internship = mock(Internship.class);
        when(internship.getId()).thenReturn(20L);
        when(internship.getOrganisationId()).thenReturn(1L);
        when(internship.getInternId()).thenReturn(2L);
        when(internships.findByIdForUpdate(20L))
                .thenReturn(Optional.of(internship));
        when(agreements.findByOrganisationIdOrderByEffectiveFromDesc(1L))
                .thenReturn(List.of());
        when(agreements.save(any(StipendAgreement.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.create(new CreateStipendAgreementRequest(
                20L,
                new BigDecimal("4500.00"),
                LocalDate.of(2027, 1, 1),
                LocalDate.of(2027, 6, 30),
                25,
                "Monthly internship stipend"
        ));

        assertEquals(new BigDecimal("4500.00"), response.monthlyAmount());
        assertEquals("ZAR", response.currency());
        assertEquals(1L, response.organisationId());
        verify(agreements).save(any(StipendAgreement.class));
    }

    @Test
    void shouldRejectStipendForAnotherOrganisation() {
        Internship internship = mock(Internship.class);
        when(internship.getId()).thenReturn(20L);
        when(internship.getOrganisationId()).thenReturn(99L);
        when(internships.findByIdForUpdate(20L))
                .thenReturn(Optional.of(internship));

        assertThrows(
                org.springframework.security.access.AccessDeniedException.class,
                () -> service.create(new CreateStipendAgreementRequest(
                        20L,
                        new BigDecimal("4500.00"),
                        LocalDate.of(2027, 1, 1),
                        null,
                        25,
                        null
                ))
        );

        verify(agreements, never()).save(any(StipendAgreement.class));
    }
}
