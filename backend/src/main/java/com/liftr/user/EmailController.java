package com.liftr.user;

import com.liftr.common.security.AuthUser;
import com.liftr.user.dto.EmailUpdatesRequest;
import com.liftr.user.dto.UnsubscribeRequest;
import com.liftr.user.dto.UserResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Email preferences")
@RestController
@RequiredArgsConstructor
public class EmailController {

    private final EmailPreferenceService emailPreferences;
    private final UserService userService;

    /** Public: the one-click link in emails. The signed token proves which account it is. */
    @PostMapping("/api/email/unsubscribe")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unsubscribe(@Valid @RequestBody UnsubscribeRequest request) {
        emailPreferences.unsubscribe(request.u(), request.t());
    }

    /** The switch in Settings. */
    @PutMapping("/api/users/me/email-updates")
    public UserResponse setEmailUpdates(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody EmailUpdatesRequest request) {
        emailPreferences.setEmailUpdates(user.id(), request.enabled());
        return userService.getMe(user.id());
    }
}
