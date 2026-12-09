package za.co.kgosix.learn.config;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

@Configuration
public class SecurityConfig {

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration
    ) throws Exception {

        return configuration.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http
    ) throws Exception {

        CookieCsrfTokenRepository csrfRepository =
                CookieCsrfTokenRepository.withHttpOnlyFalse();

        CsrfTokenRequestAttributeHandler csrfHandler =
                new CsrfTokenRequestAttributeHandler();

        http

                // CSRF PROTECTION
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfRepository)
                        .csrfTokenRequestHandler(csrfHandler)
                )

                .authorizeHttpRequests(authorize -> authorize

                        // INTERNAL ERROR DISPATCHES
                        .dispatcherTypeMatchers(
                                DispatcherType.ERROR
                        ).permitAll()

                        // PUBLIC ENDPOINTS
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/health",
                                "/api/csrf",
                                "/api/business-registrations/legal-versions"
                        ).permitAll()

                        // PUBLIC AUTHENTICATION ENDPOINTS
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/auth/login",
                                "/api/auth/forgot-password",
                                "/api/auth/reset-password"
                        ).permitAll()

                        // PUBLIC BUSINESS REGISTRATION
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/business-registrations",
                                "/api/business-registrations/verify-email",
                                "/api/business-registrations/activate",
                                "/api/business-registrations/resend-email"
                        ).permitAll()

                        // PUBLIC INVITATION ACCEPTANCE
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/invitations/accept"
                        ).permitAll()

                        // ORGANISATION ADMIN: INVITATIONS
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/organisation/invitations",
                                "/api/organisation/invitations/*"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/organisation/invitations",
                                "/api/organisation/invitations/*/resend",
                                "/api/organisation/invitations/*/cancel"
                        ).hasRole("ADMIN")

                        // HR: pending queue and decisions are HR-only. Review history is shared with authorised internship participants.
                        .requestMatchers(HttpMethod.GET, "/api/hr/pending").hasRole("HR")
                        .requestMatchers(HttpMethod.POST, "/api/hr/logbook-entries/*/review").hasRole("HR")
                        .requestMatchers(HttpMethod.GET, "/api/hr/logbook-entries/*/history").hasAnyRole("HR", "ADMIN", "PLATFORM_ADMIN", "SUPERVISOR", "INTERN")

                        // PRIVATE LOGBOOK EVIDENCE
                        .requestMatchers(HttpMethod.POST, "/api/logbook-entries/*/evidence").hasRole("INTERN")
                        .requestMatchers(HttpMethod.GET, "/api/logbook-entries/*/evidence", "/api/logbook-entries/evidence/*/download").hasAnyRole("PLATFORM_ADMIN", "ADMIN", "HR", "SUPERVISOR", "INTERN")

                        // STIPEND RECORDS
                        .requestMatchers(HttpMethod.POST, "/api/stipends").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/stipends/*/payments").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/stipends/payments/export").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/stipends/**").hasAnyRole("PLATFORM_ADMIN", "ADMIN", "HR", "INTERN")

                        // PLATFORM ADMIN: DASHBOARD METRICS
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/platform/dashboard"
                        ).hasRole("PLATFORM_ADMIN")

                        // PLATFORM ADMIN: READ-ONLY INTERNSHIP OVERSIGHT
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/platform/internships"
                        ).hasRole("PLATFORM_ADMIN")

                        // PLATFORM ADMIN: BUSINESS REGISTRATIONS
                        .requestMatchers(
                                "/api/platform/business-registrations",
                                "/api/platform/business-registrations/**"
                        ).hasRole("PLATFORM_ADMIN")

                        // AUTHENTICATED USER
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/auth/me"
                        ).authenticated()

                        // PLATFORM ADMIN: ORGANISATION MANAGEMENT
                        .requestMatchers(
                                "/api/organisations",
                                "/api/organisations/**"
                        ).hasRole("PLATFORM_ADMIN")

                        // PLATFORM ADMIN: ORGANISATION ADMIN CREATION
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/organisation-admins"
                        ).hasRole("PLATFORM_ADMIN")

                        // ORGANISATION ADMIN: OWN ORGANISATION
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/organisation/me"
                        ).hasRole("ADMIN")

                        // ORGANISATION ADMIN: USER MANAGEMENT
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/organisation/users/assignable",
                                "/api/organisation/users",
                                "/api/organisation/users/*"
                        ).hasRole("ADMIN")

                        // DISABLE DIRECT USER CREATION
                        // Interns, supervisors and HR reviewers must accept invitations.
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/organisation/users"
                        ).denyAll()

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/organisation/users/*"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/organisation/users/*/status"
                        ).hasRole("ADMIN")

                        // INTERNSHIP CREATION
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/internships"
                        ).hasAnyRole(
                                "PLATFORM_ADMIN",
                                "ADMIN"
                        )

                        // INTERNSHIP STATUS
                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/internships/*/status"
                        ).hasRole("ADMIN")

                        // MY INTERNSHIPS
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/internships/mine"
                        ).authenticated()

                        // SUPERVISOR DASHBOARD
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/internships/supervisor-dashboard"
                        ).hasRole("SUPERVISOR")

                        // ORGANISATION PROGRESS DASHBOARD
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/internships/progress-dashboard"
                        ).hasRole("ADMIN")

                        // INTERNSHIP HOURS SUMMARY
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/internships/*/hours-summary"
                        ).hasAnyRole(
                                "PLATFORM_ADMIN",
                                "ADMIN",
                                "HR",
                                "SUPERVISOR",
                                "INTERN"
                        )

                        // MONTHLY PDF REPORT
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/reports/internships/*/monthly"
                        ).hasAnyRole(
                                "PLATFORM_ADMIN",
                                "ADMIN",
                                "HR",
                                "SUPERVISOR",
                                "INTERN"
                        )

                        // LOGBOOK CREATION
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/logbook-entries"
                        ).hasRole("INTERN")

                        // LOGBOOK VISIBILITY
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/logbook-entries/internship/*"
                        ).authenticated()

                        // LOGBOOK AUDIT HISTORY
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/logbook-entries/*/audit-history"
                        ).hasAnyRole(
                                "PLATFORM_ADMIN",
                                "ADMIN",
                                "HR",
                                "SUPERVISOR",
                                "INTERN"
                        )

                        // LOGBOOK EDITING
                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/logbook-entries/*"
                        ).hasRole("INTERN")

                        // LOGBOOK SUBMISSION
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/logbook-entries/*/submit"
                        ).hasRole("INTERN")

                        // SUPERVISOR APPROVAL AND REJECTION
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/logbook-entries/*/approve",
                                "/api/logbook-entries/*/reject"
                        ).hasRole("SUPERVISOR")

                        // NOTIFICATIONS
                        .requestMatchers(
                                "/api/notifications",
                                "/api/notifications/**"
                        ).authenticated()

                        // DENY ALL OTHER REQUESTS
                        .anyRequest().denyAll()
                )

                // SERVER-SIDE SESSIONS
                .sessionManagement(session -> session
                        .sessionCreationPolicy(
                                SessionCreationPolicy.IF_REQUIRED
                        )
                        .sessionFixation(fixation ->
                                fixation.changeSessionId()
                        )
                )

                // SESSION LOGOUT
                .logout(logout -> logout
                        .logoutUrl("/api/auth/logout")
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                        .deleteCookies(
                                "JSESSIONID",
                                "XSRF-TOKEN"
                        )
                        .logoutSuccessHandler(
                                (request, response, authentication) ->
                                        response.setStatus(
                                                HttpServletResponse.SC_NO_CONTENT
                                        )
                        )
                )

                // AUTHENTICATION ERRORS
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(
                                (request, response, exception) -> {

                                    response.setStatus(
                                            HttpServletResponse.SC_UNAUTHORIZED
                                    );

                                    response.setContentType(
                                            MediaType.APPLICATION_JSON_VALUE
                                    );

                                    response.getWriter().write(
                                            "{\"error\":\"Unauthorized\"}"
                                    );
                                }
                        )

                        .accessDeniedHandler(
                                (request, response, exception) -> {

                                    response.setStatus(
                                            HttpServletResponse.SC_FORBIDDEN
                                    );

                                    response.setContentType(
                                            MediaType.APPLICATION_JSON_VALUE
                                    );

                                    response.getWriter().write(
                                            "{\"error\":\"Forbidden\"}"
                                    );
                                }
                        )
                )

                .formLogin(form -> form.disable())

                .httpBasic(basic -> basic.disable());

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {

        return new BCryptPasswordEncoder(12);
    }
}