package com.liftr.user;

import com.liftr.auth.AuthService;
import com.liftr.auth.dto.AuthResponse;
import com.liftr.common.security.AuthUser;
import com.liftr.user.dto.ChangePasswordRequest;
import com.liftr.user.dto.DeleteAccountRequest;
import com.liftr.user.dto.MonthlyExportRequest;
import com.liftr.user.dto.UserResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Users")
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final AuthService authService;

    /** @AuthenticationPrincipal gives us the user from the JWT; there is no user id in the URL. */
    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal AuthUser user) {
        return userService.getMe(user.id());
    }

    /** Opt in or out of the monthly data PDF email. */
    @PutMapping("/me/monthly-export")
    public UserResponse monthlyExport(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody MonthlyExportRequest request) {
        return userService.setMonthlyExport(user.id(), request);
    }

    /**
     * Changing the password signs out every other device (their tokens stop working).
     * This device gets a new token in the reply, so it stays signed in.
     */
    @PutMapping("/change-password")
    public AuthResponse changePassword(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(user.id(), request);
        return authService.freshToken(user.id(), user.remember());
    }

    /** Deletes the account and, through the database's ON DELETE CASCADE, every log that belongs to it. */
    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAccount(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody DeleteAccountRequest request) {
        userService.deleteAccount(user.id(), request);
    }
}
