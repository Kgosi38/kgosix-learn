
package za.co.kgosix.learn.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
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
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http
    ) throws Exception {

        CookieCsrfTokenRepository csrfRepository =
                CookieCsrfTokenRepository.withHttpOnlyFalse();

        CsrfTokenRequestAttributeHandler csrfHandler =
                new CsrfTokenRequestAttributeHandler();

        http
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfRepository)
                        .csrfTokenRequestHandler(csrfHandler)
                )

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

                        // =================================================
                        // AUTHENTICATED USER DETAILS
                        // =================================================

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/auth/me"
                        ).authenticated()

                        // =================================================
                        // PLATFORM ADMIN
                        // =================================================

                        .requestMatchers(
                                "/api/organisations",
                                "/api/organisations/**"
                        ).hasRole("PLATFORM_ADMIN")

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
                        // MY INTERNSHIPS
                        // =================================================

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/internships/mine"
                        ).authenticated()

                        // =================================================
                        // INTERNSHIP PROGRESS DASHBOARD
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
                        // DENY EVERYTHING ELSE
                        // =================================================

                        .anyRequest().denyAll()
                )

                .sessionManagement(session -> session
                        .sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .httpBasic(Customizer.withDefaults())

                .formLogin(form -> form.disable());

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }
}
