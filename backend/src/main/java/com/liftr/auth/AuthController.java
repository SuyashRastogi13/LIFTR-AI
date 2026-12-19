package com.liftr.auth;

import com.liftr.auth.dto.AuthResponse;
import com.liftr.auth.dto.LoginRequest;
import com.liftr.auth.dto.ForgotPasswordRequest;
import com.liftr.auth.dto.RegisterRequest;
import com.liftr.auth.dto.ResetPasswordRequest;
import com.liftr.auth.reset.PasswordResetService;
import com.liftr.common.security.IpRateLimiter;
import com.liftr.common.security.IpRateLimiter.Action;
import com.liftr.common.web.ClientIp;
import jakarta.servlet.http.HttpServletRequest;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** Controllers only map HTTP to service calls. No business logic here. */
@Tag(name = "Auth")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final PasswordResetService passwordResetService;
    private final IpRateLimiter ipLimiter;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request, HttpServletRequest http) {
        ipLimiter.acquire(Action.REGISTER, ClientIp.of(http));
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        ipLimiter.acquire(Action.LOGIN, ClientIp.of(http));
        return authService.login(request);
    }

    /** Always 202, whether or not the email has an account. */
    @PostMapping("/forgot-password")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void forgotPassword(@Valid @RequestBody ForgotPasswordRequest request, HttpServletRequest http) {
        ipLimiter.acquire(Action.PASSWORD_RESET, ClientIp.of(http));
        passwordResetService.requestReset(request.email());
    }

    @PostMapping("/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@Valid @RequestBody ResetPasswordRequest request, HttpServletRequest http) {
        ipLimiter.acquire(Action.PASSWORD_RESET, ClientIp.of(http));
        passwordResetService.resetPassword(request.token(), request.password());
    }
}
