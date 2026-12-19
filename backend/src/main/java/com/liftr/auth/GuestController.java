package com.liftr.auth;

import com.liftr.auth.dto.AuthResponse;
import com.liftr.auth.dto.RegisterRequest;
import com.liftr.common.security.AuthUser;
import com.liftr.common.security.IpRateLimiter;
import com.liftr.common.security.IpRateLimiter.Action;
import com.liftr.common.web.ClientIp;
import com.liftr.common.web.ClientZone;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.ZoneId;

@Tag(name = "Guest mode")
@RestController
@RequiredArgsConstructor
public class GuestController {

    private final GuestService guestService;
    private final IpRateLimiter ipLimiter;

    /** Public: starts a guest session with sample data. */
    @PostMapping("/api/auth/guest")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse start(@ClientZone ZoneId zone, HttpServletRequest http) {
        ipLimiter.acquire(Action.GUEST, ClientIp.of(http));
        return guestService.start(zone);
    }

    /** Saves the signed-in guest as a normal account with this name, email and password. */
    @PostMapping("/api/users/me/claim")
    public AuthResponse claim(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody RegisterRequest request,
                              HttpServletRequest http) {
        ipLimiter.acquire(Action.REGISTER, ClientIp.of(http));
        return guestService.claim(user.id(), request);
    }

    @DeleteMapping("/api/users/me/guest")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void leave(@AuthenticationPrincipal AuthUser user) {
        guestService.leave(user.id());
    }
}
