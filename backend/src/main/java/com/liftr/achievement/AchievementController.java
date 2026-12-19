package com.liftr.achievement;

import com.liftr.common.security.AuthUser;
import com.liftr.common.web.ClientZone;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.ZoneId;

@Tag(name = "Achievements")
@RestController
@RequiredArgsConstructor
public class AchievementController {

    private final AchievementService achievementService;

    @GetMapping("/api/achievements")
    public AchievementResponse summary(@AuthenticationPrincipal AuthUser user, @ClientZone ZoneId zone) {
        return achievementService.summary(user.id(), LocalDate.now(zone), zone);
    }
}
