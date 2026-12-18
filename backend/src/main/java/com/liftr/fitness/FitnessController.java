package com.liftr.fitness;

import com.liftr.common.security.AuthUser;
import com.liftr.fitness.dto.CalculationsResponse;
import com.liftr.fitness.dto.TargetsResponse;
import com.liftr.fitness.dto.UpdateTargetsRequest;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Fitness")
@RestController
@RequestMapping("/api/fitness")
@RequiredArgsConstructor
public class FitnessController {

    private final FitnessService fitnessService;

    @GetMapping("/calculations")
    public CalculationsResponse calculations(@AuthenticationPrincipal AuthUser user) {
        return fitnessService.calculations(user.id());
    }

    @GetMapping("/targets")
    public TargetsResponse targets(@AuthenticationPrincipal AuthUser user) {
        return fitnessService.targets(user.id());
    }

    @PutMapping("/targets")
    public TargetsResponse updateTargets(@AuthenticationPrincipal AuthUser user,
                                         @Valid @RequestBody UpdateTargetsRequest request) {
        return fitnessService.updateTargets(user.id(), request);
    }
}
