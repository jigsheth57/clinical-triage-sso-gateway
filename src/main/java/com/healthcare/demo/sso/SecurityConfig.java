package com.healthcare.demo.sso;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    /** Every request requires an authenticated SSO (p-identity) session. */
    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(a -> a.requestMatchers("/actuator/health", "/readiness").permitAll().anyRequest().authenticated())
            .oauth2Login(Customizer.withDefaults())
            // The UI's fetch() calls are same-origin and unauthenticated by CSRF token; the session cookie is SameSite=Lax.
            .csrf(c -> c.ignoringRequestMatchers("/api/**"));
        return http.build();
    }
}
