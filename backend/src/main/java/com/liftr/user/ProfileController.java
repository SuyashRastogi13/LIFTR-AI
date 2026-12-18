package com.liftr.user;

import com.liftr.common.security.AuthUser;
import com.liftr.user.dto.ProfileRequest;
import com.liftr.user.dto.ProfileResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Users")
@RestController
@RequestMapping("/api/users/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;

    @GetMapping
    public ProfileResponse get(@AuthenticationPrincipal AuthUser user) {
        return profileService.getProfile(user.id());
    }

    @PutMapping
    public ProfileResponse save(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody ProfileRequest request) {
        return profileService.saveProfile(user.id(), request);
    }
}
