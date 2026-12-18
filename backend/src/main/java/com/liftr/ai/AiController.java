package com.liftr.ai;

import com.liftr.ai.dto.AiStatusResponse;
import com.liftr.ai.dto.ChatRequest;
import com.liftr.ai.dto.ChatResponse;
import com.liftr.ai.dto.PlanDraftResponse;
import com.liftr.ai.dto.PlanGenerateRequest;
import com.liftr.common.security.AuthUser;
import com.liftr.common.web.ClientZone;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.ZoneId;

/** AI coach endpoints. Thin on purpose: limits, context and fallbacks live in the services. */
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiCoachService coachService;
    private final AiPlanService planService;

    @GetMapping("/status")
    public AiStatusResponse status(@AuthenticationPrincipal AuthUser user) {
        return coachService.status(user.id());
    }

    @PostMapping("/chat")
    public ChatResponse chat(@AuthenticationPrincipal AuthUser user, @ClientZone ZoneId zone,
                             @Valid @RequestBody ChatRequest req) {
        return coachService.chat(user.id(), req, zone);
    }

    /** Returns a draft plan. It is not saved; the user saves it through POST /api/workout-plans. */
    @PostMapping("/workout-plan")
    public PlanDraftResponse generatePlan(@AuthenticationPrincipal AuthUser user,
                                          @Valid @RequestBody PlanGenerateRequest req) {
        return planService.generate(user.id(), req);
    }
}
