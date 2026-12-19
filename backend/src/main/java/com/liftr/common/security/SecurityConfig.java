package com.liftr.common.security;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.security.web.header.writers.StaticHeadersWriter;
import org.springframework.security.web.util.matcher.AnyRequestMatcher;

/**
 * Security rules: which URLs are public, and where the JWT filter sits.
 */
@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    static final String CONTENT_SECURITY_POLICY = String.join("; ",
            "default-src 'self'",
            "script-src 'self'",
            "style-src 'self' 'unsafe-inline'",
            "img-src 'self' data: blob:",
            "font-src 'self' data:",
            // Sentry error reports go to *.ingest.sentry.io (only when a DSN is set).
            "connect-src 'self' https://*.sentry.io",
            "worker-src 'self'",
            "manifest-src 'self'",
            "object-src 'none'",
            "base-uri 'self'",
            "form-action 'self'",
            "frame-ancestors 'none'");

    private final JwtAuthFilter jwtAuthFilter;
    private final JsonAuthEntryPoint authEntryPoint;

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // CSRF protection is for cookie-based sessions. We send a token in a header, so it's off.
            .csrf(AbstractHttpConfigurer::disable)
            .cors(Customizer.withDefaults())          // uses the bean from CorsConfig
            // STATELESS: the server keeps no login session; every request carries its own token.
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .httpBasic(AbstractHttpConfigurer::disable)
            .formLogin(AbstractHttpConfigurer::disable)
            .exceptionHandling(e -> e.authenticationEntryPoint(authEntryPoint))
            .headers(h -> h
                // Content Security Policy: the browser only runs scripts that come from this
                // site, so even if someone slipped HTML into a page it couldn't load or run
                // anything that steals the login token. Inline styles stay allowed because
                // the charts set style attributes.
                .contentSecurityPolicy(csp -> csp.policyDirectives(CONTENT_SECURITY_POLICY))
                // Links to other sites don't carry our URL (reset links have a token in them).
                .referrerPolicy(r -> r.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.SAME_ORIGIN))
                // Always use HTTPS for this site from now on. Render serves HTTPS and passes the
                // request on as plain HTTP, so send it for every request; browsers ignore it on http://localhost.
                .httpStrictTransportSecurity(hsts -> hsts
                        .requestMatcher(AnyRequestMatcher.INSTANCE)
                        .maxAgeInSeconds(31_536_000))
                // Camera stays allowed for this site only (for a future form-check feature).
                .addHeaderWriter(new StaticHeadersWriter("Permissions-Policy",
                        "camera=(self), microphone=(), geolocation=(), payment=(), usb=()")))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/email/unsubscribe").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/public/config").permitAll()
                .requestMatchers("/actuator/health", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                .requestMatchers("/error").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/**").authenticated()
                // Everything else is the React app's files (index.html, JS, CSS,
                // icons), which are public; the data behind them is under /api.
                .anyRequest().permitAll())
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    /**
     * BCrypt hashes passwords with a random salt and a deliberate slowness
     * (cost 10 = 2^10 rounds), so stolen hashes are very expensive to crack.
     */
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
