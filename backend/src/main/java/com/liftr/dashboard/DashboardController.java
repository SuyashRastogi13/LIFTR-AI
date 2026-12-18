package com.liftr.dashboard;

import com.liftr.common.security.AuthUser;
import com.liftr.common.web.ClientZone;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.ZoneId;

@Tag(name = "Dashboard")
@RestController
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/api/dashboard/summary")
    public DashboardResponse summary(@AuthenticationPrincipal AuthUser user, @ClientZone ZoneId zone) {
        return dashboardService.summary(user.id(), LocalDate.now(zone), zone);
    }
}
