
package za.co.kgosix.learn.config;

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
                // =========================================================
                // CSRF PROTECTION
                // =========================================================
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfRepository)
                        .csrfTokenRequestHandler(csrfHandler)
                )

                // =========================================================
                // ENDPOINT AUTHORISATION
                // =========================================================
                .authorizeHttpRequests(authorize -> authorize

                        // =================================================
                        // PUBLIC ENDPOINTS
                        // =================================================
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/health"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/csrf"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/auth/login"
                        ).permitAll()

                        // =================================================
                        // AUTHENTICATED USER
                        // =================================================
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/auth/me"
                        ).authenticated()

                        // =================================================
                        // PLATFORM ADMIN: ORGANISATION MANAGEMENT
                        // =================================================
                        .requestMatchers(
                                "/api/organisations",
                                "/api/organisations/**"
                        ).hasRole("PLATFORM_ADMIN")

                        // =================================================
                        // PLATFORM ADMIN: ORGANISATION ADMIN CREATION
                        // =================================================
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/organisation-admins"
                        ).hasRole("PLATFORM_ADMIN")

                        // =================================================
                        // ORGANISATION ADMIN: VIEW OWN ORGANISATION
                        // =================================================
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/organisation/me"
                        ).hasRole("ADMIN")

                        // =================================================
                        // ORGANISATION ADMIN: LIST ASSIGNABLE USERS
                        // =================================================
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/organisation/users/assignable"
                        ).hasRole("ADMIN")

                        // =================================================
                        // ORGANISATION ADMIN: VIEW USER DIRECTORY
                        // =================================================
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/organisation/users"
                        ).hasRole("ADMIN")

                        // =================================================
                        // ORGANISATION ADMIN: VIEW INDIVIDUAL USER
                        // =================================================
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/organisation/users/*"
                        ).hasRole("ADMIN")

                        // =================================================
                        // ORGANISATION ADMIN: CREATE INTERN OR SUPERVISOR
                        // =================================================
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/organisation/users"
                        ).hasRole("ADMIN")

                        // =================================================
                        // ORGANISATION ADMIN: UPDATE USER DETAILS
                        // =================================================
                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/organisation/users/*"
                        ).hasRole("ADMIN")

                        // =================================================
                        // ORGANISATION ADMIN: ACTIVATE OR DEACTIVATE USER
                        // =================================================
                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/organisation/users/*/status"
                        ).hasRole("ADMIN")

                        // =================================================
                        // INTERNSHIP CREATION
                        // =================================================
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/internships"
                        ).hasAnyRole(
                                "PLATFORM_ADMIN",
                                "ADMIN"
                        )

                        // =================================================
                        // ORGANISATION ADMIN: INTERNSHIP STATUS CHANGES
                        // =================================================
                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/internships/*/status"
                        ).hasRole("ADMIN")

                        // =================================================
                        // MY INTERNSHIPS
                        // =================================================
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/internships/mine"
                        ).authenticated()

                        // =================================================
                        // SUPERVISOR DASHBOARD
                        // =================================================
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/internships/supervisor-dashboard"
                        ).hasRole("SUPERVISOR")

                        // =================================================
                        // ORGANISATION INTERNSHIP PROGRESS DASHBOARD
                        // =================================================
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/internships/progress-dashboard"
                        ).hasRole("ADMIN")

                        // =================================================
                        // INTERNSHIP HOURS SUMMARY
                        // =================================================
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/internships/*/hours-summary"
                        ).hasAnyRole(
                                "PLATFORM_ADMIN",
                                "ADMIN",
                                "SUPERVISOR",
                                "INTERN"
                        )

                        // =================================================
                        // MONTHLY PDF REPORT DOWNLOAD
                        // =================================================
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/reports/internships/*/monthly"
                        ).hasAnyRole(
                                "PLATFORM_ADMIN",
                                "ADMIN",
                                "SUPERVISOR",
                                "INTERN"
                        )

                        // =================================================
                        // LOGBOOK CREATION
                        // =================================================
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/logbook-entries"
                        ).hasRole("INTERN")

                        // =================================================
                        // LOGBOOK VISIBILITY
                        // =================================================
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/logbook-entries/internship/*"
                        ).authenticated()

                        // =================================================
                        // LOGBOOK AUDIT HISTORY
                        // =================================================
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/logbook-entries/*/audit-history"
                        ).hasAnyRole(
                                "PLATFORM_ADMIN",
                                "ADMIN",
                                "SUPERVISOR",
                                "INTERN"
                        )

                        // =================================================
                        // LOGBOOK EDITING
                        // =================================================
                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/logbook-entries/*"
                        ).hasRole("INTERN")

                        // =================================================
                        // LOGBOOK SUBMISSION
                        // =================================================
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/logbook-entries/*/submit"
                        ).hasRole("INTERN")

                        // =================================================
                        // SUPERVISOR APPROVAL
                        // =================================================
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/logbook-entries/*/approve"
                        ).hasRole("SUPERVISOR")

                        // =================================================
                        // SUPERVISOR REJECTION
                        // =================================================
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/logbook-entries/*/reject"
                        ).hasRole("SUPERVISOR")

                        // =================================================
                        // NOTIFICATIONS: SIGNED-IN USERS ONLY
                        // =================================================
                        .requestMatchers(
                                "/api/notifications",
                                "/api/notifications/**"
                        ).authenticated()

                        // =================================================
                        // DENY ALL OTHER REQUESTS
                        // =================================================
                        .anyRequest().denyAll()
                )

                // =========================================================
                // SERVER-SIDE SESSIONS
                // =========================================================
                .sessionManagement(session -> session
                        .sessionCreationPolicy(
                                SessionCreationPolicy.IF_REQUIRED
                        )
                        .sessionFixation(fixation ->
                                fixation.changeSessionId()
                        )
                )

                // =========================================================
                // SESSION LOGOUT
                // =========================================================
                .logout(logout -> logout
                        .logoutUrl("/api/auth/logout")
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                        .deleteCookies(
                                "JSESSIONID",
                                "XSRF-TOKEN"
                        )
                        .logoutSuccessHandler(
                                (request, response, authentication) -> {
                                    response.setStatus(
                                            HttpServletResponse.SC_NO_CONTENT
                                    );
                                }
                        )
                )

                // =========================================================
                // UNAUTHENTICATED API RESPONSES
                // =========================================================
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
                )

                // =========================================================
                // DISABLE HTTP BASIC AUTHENTICATION
                // =========================================================
                .httpBasic(basic -> basic.disable())

                // =========================================================
                // DISABLE DEFAULT FORM LOGIN
                // =========================================================
                .formLogin(form -> form.disable());

        return http.build();
    }

    // =========================================================
    // PASSWORD HASHING
    // =========================================================
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }
}
