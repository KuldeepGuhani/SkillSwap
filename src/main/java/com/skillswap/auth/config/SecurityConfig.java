package com.skillswap.auth.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
class SecurityConfig {

    @Bean
    BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        // Resource APIs require bearer tokens. Browser session POSTs require
        // a custom header, same-origin requests and a SameSite cookie.
        http.csrf(csrf -> csrf.disable());
        http.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));

        // Spring checks these rules from top to bottom.
        http.authorizeHttpRequests(auth -> {
            auth.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll();

            // Register and log in without an access token.
            auth.requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login").permitAll();
            auth.requestMatchers(HttpMethod.POST, "/api/auth/forgot-password", "/api/auth/reset-password",
                    "/api/auth/verify-email").permitAll();
            auth.requestMatchers(HttpMethod.GET, "/api/auth/account-links", "/", "/index.html", "/assets/**", "/login",
                    "/forgot-password", "/reset-password", "/verify-email", "/feed", "/skills", "/matches",
                    "/requests", "/sessions", "/discover", "/notifications", "/profile",
                    "/messages", "/messages/*", "/reviews", "/reviews/*").permitAll();

            // AuthService checks the refresh token supplied in the request body.
            auth.requestMatchers(HttpMethod.POST, "/api/auth/refresh", "/api/auth/logout").permitAll();
            auth.requestMatchers(HttpMethod.POST, "/api/auth/browser/**").permitAll();

            auth.requestMatchers("/api/auth/me").hasRole("USER");
            // ChatSocketConfig authenticates the STOMP CONNECT frame.
            auth.requestMatchers(HttpMethod.GET, "/api/chat-socket").permitAll();
            auth.requestMatchers(HttpMethod.GET, "/docs", "/swagger-ui/**", "/v3/api-docs/**").permitAll();
            auth.anyRequest().authenticated();
        });

        // Spring validates the Bearer token using the beans in JwtConfig.
        http.oauth2ResourceServer(server -> server.jwt(Customizer.withDefaults()));

        return http.build();
    }
}
