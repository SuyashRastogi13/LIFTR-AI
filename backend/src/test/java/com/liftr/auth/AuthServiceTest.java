package com.liftr.auth;

import com.liftr.auth.dto.LoginRequest;
import com.liftr.auth.dto.RegisterRequest;
import com.liftr.common.exception.ConflictException;
import com.liftr.common.security.JwtService;
import com.liftr.user.User;
import com.liftr.user.UserRepository;
import com.liftr.user.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Mockito replaces the service's dependencies with fakes ("mocks"), so we test
 * AuthService's own logic without a database.
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock UserRepository userRepository;
    @Mock UserService userService;
    @Mock PasswordEncoder passwordEncoder;
    @Mock JwtService jwtService;
    @Mock LoginAttemptLimiter loginLimiter;
    @Mock com.liftr.common.config.AppProperties appProperties;
    @Mock WelcomeEmailService welcomeEmail;
    @InjectMocks AuthService authService;

    @Test
    void registerStoresAHashNotThePlainPassword() {
        when(userRepository.existsByEmailIgnoreCase("sam@example.com")).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("HASHED");

        authService.register(new RegisterRequest("Sam", "  Sam@Example.com ", "secret123"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getPasswordHash()).isEqualTo("HASHED");
        assertThat(saved.getValue().getEmail()).isEqualTo("sam@example.com");
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(userRepository.existsByEmailIgnoreCase("sam@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(new RegisterRequest("Sam", "sam@example.com", "secret123")))
                .isInstanceOf(ConflictException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void loginWithWrongPasswordFails() {
        User user = new User("sam@example.com", "HASHED", "Sam");
        when(userRepository.findByEmailIgnoreCase("sam@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "HASHED")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("sam@example.com", "wrong")))
                .isInstanceOf(BadCredentialsException.class);
        verify(jwtService, never()).createToken(any(), any(), any(), any());
    }

    @Test
    void loginWithUnknownEmailFailsTheSameWay() {
        when(userRepository.findByEmailIgnoreCase("nobody@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("nobody@example.com", "whatever1")))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Invalid email or password");
    }
}
