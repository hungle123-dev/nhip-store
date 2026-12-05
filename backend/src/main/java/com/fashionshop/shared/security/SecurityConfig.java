package com.fashionshop.shared.security;

import java.util.Map;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import tools.jackson.databind.json.JsonMapper;

/**
 * URL-level rules are coarse (admin API needs a back-office role); fine-grained rules live on use cases
 * with {@code @PreAuthorize} (architecture.md 9). Until M3 the only way in is HTTP Basic with the
 * {@link DevAccountsProperties} accounts; M3 swaps that for the JWT cookie of ADR-0007 without touching the API.
 */
@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
@EnableConfigurationProperties(DevAccountsProperties.class)
class SecurityConfig {

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http, JsonMapper json) throws Exception {
        var handlers = new ProblemDetailsAuthenticationHandlers(json);
        return http.authorizeHttpRequests(auth -> auth.requestMatchers("/api/v1/admin/**")
                        .hasAnyRole(Roles.ADMIN, Roles.STAFF)
                        .requestMatchers("/actuator/health/**", "/actuator/info")
                        .permitAll()
                        .requestMatchers("/actuator/**")
                        .hasRole(Roles.ADMIN)
                        .anyRequest()
                        .permitAll())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // TODO(ADR-0007): enable double-submit CSRF together with the cookie session in M3.
                // HTTP Basic sends no cookie, so there is nothing to forge until then.
                .csrf(csrf -> csrf.disable())
                .httpBasic(basic -> basic.authenticationEntryPoint(handlers.unauthorized()))
                .exceptionHandling(ex ->
                        ex.authenticationEntryPoint(handlers.unauthorized()).accessDeniedHandler(handlers.forbidden()))
                .build();
    }

    /**
     * Argon2id for new hashes; the {@code {id}} prefix keeps older formats verifiable, so the algorithm can
     * change later without forcing password resets (architecture.md 9).
     */
    @Bean
    PasswordEncoder passwordEncoder() {
        Map<String, PasswordEncoder> encoders = Map.of(
                "argon2",
                Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8(),
                "bcrypt",
                new BCryptPasswordEncoder());
        return new DelegatingPasswordEncoder("argon2", encoders);
    }

    /**
     * Declared even when empty so Spring Boot never creates its default user with a random password.
     */
    @Bean
    UserDetailsService userDetailsService(DevAccountsProperties devAccounts, PasswordEncoder encoder) {
        var users = new InMemoryUserDetailsManager();
        devAccounts
                .signIns()
                .forEach(signIn -> users.createUser(User.withUsername(signIn.username())
                        .password(encoder.encode(signIn.password()))
                        .roles(signIn.role())
                        .build()));
        return users;
    }
}
