package com.liftr.common.security;

import com.liftr.user.User;
import com.liftr.user.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * Runs once for every request, before the controllers.
 * If there's a valid "Authorization: Bearer <token>" header, it records the user
 * in Spring Security's context. If not, the request carries on unauthenticated and
 * SecurityConfig decides whether that's allowed (public endpoints) or a 401.
 *
 * A valid signature is not enough on its own: the account must still exist, and the
 * token's password stamp must match the current password. So after a password change
 * or reset, tokens on every other device stop working at once. The role is also taken
 * from the database, so promoting or demoting an admin takes effect immediately.
 */
@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final String PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final UserRepository userRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith(PREFIX)) {
            jwtService.parseToken(header.substring(PREFIX.length()))
                    .flatMap(this::currentUser)
                    .ifPresent(user -> {
                        var auth = new UsernamePasswordAuthenticationToken(
                                user, null, List.of(new SimpleGrantedAuthority("ROLE_" + user.role())));
                        SecurityContextHolder.getContext().setAuthentication(auth);
                    });
        }
        chain.doFilter(request, response);
    }

    private Optional<AuthUser> currentUser(JwtService.TokenData token) {
        if (token.passwordStamp() == null) {
            return Optional.empty(); // issued before stamps existed: log in again
        }
        return userRepository.findById(token.user().id())
                .filter(u -> token.passwordStamp().equals(JwtService.passwordStamp(u.getPasswordHash())))
                .map(u -> toAuthUser(u, token.user().remember()));
    }

    private static AuthUser toAuthUser(User u, boolean remember) {
        return new AuthUser(u.getId(), u.getEmail(), u.getRole().name(), remember);
    }
}
