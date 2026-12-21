package com.liftr.auth;

import com.liftr.common.config.AppProperties;
import com.liftr.user.Role;

import com.liftr.auth.dto.AuthResponse;
import com.liftr.auth.dto.LoginRequest;
import com.liftr.auth.dto.RegisterRequest;
import com.liftr.common.exception.ConflictException;
import com.liftr.common.security.JwtService;
import com.liftr.user.User;
import com.liftr.user.UserRepository;
import com.liftr.user.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/**
 * Registration and login. @RequiredArgsConstructor (Lombok) writes a constructor
 * for the final fields, and Spring injects the matching beans into it.
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final LoginAttemptLimiter loginLimiter;
    private final AppProperties appProperties;
    private final WelcomeEmailService welcomeEmail;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalize(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists");
        }
        User user = new User(email, passwordEncoder.encode(request.password()), request.fullName().trim());
        promoteIfListedAdmin(user);
        userRepository.save(user);
        welcomeEmail.sendAfterSignUp(user.getId(), user.getEmail(), user.getFullName());
        return toResponse(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String email = normalize(request.email());
        loginLimiter.checkAllowed(email);
        User user = userRepository.findByEmailIgnoreCase(email)
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElse(null);
        if (user == null) {
            loginLimiter.recordFailure(email);
            // Same message for "no such email" and "wrong password", so attackers can't probe which emails exist.
            throw new BadCredentialsException("Invalid email or password");
        }
        loginLimiter.recordSuccess(email);
        promoteIfListedAdmin(user);
        return toResponse(user, request.remember());
    }

    /** A fresh token for a signed-in user, e.g. after a password change made all older tokens invalid. */
    @Transactional(readOnly = true)
    public AuthResponse freshToken(Long userId, boolean remember) {
        return toResponse(userService.getUser(userId), remember);
    }

    private AuthResponse toResponse(User user) {
        return toResponse(user, false);
    }

    private AuthResponse toResponse(User user, boolean remember) {
        String token = jwtService.createToken(user.getId(), user.getEmail(), user.getRole().name(),
                JwtService.passwordStamp(user.getPasswordHash()), remember);
        return new AuthResponse(token, jwtService.lifetimeSeconds(remember), userService.toResponse(user));
    }

    /** The first admin comes from ADMIN_EMAILS; after that, admins can promote others in the app. */
    void promoteIfListedAdmin(User user) {
        boolean listed = appProperties.adminEmails().stream()
                .anyMatch(e -> e != null && e.trim().equalsIgnoreCase(user.getEmail()));
        if (listed && user.getRole() != Role.ADMIN) {
            user.setRole(Role.ADMIN);
        }
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
