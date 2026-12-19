package com.liftr.visit;

import com.liftr.common.security.AuthUser;
import com.liftr.common.security.IpRateLimiter;
import com.liftr.common.security.IpRateLimiter.Action;
import com.liftr.common.web.ClientIp;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Visitor stats")
@RestController
@RequiredArgsConstructor
public class VisitController {

    public record VisitRequest(@NotBlank @Size(max = 300) String path) {}

    private final VisitService visitService;
    private final IpRateLimiter ipLimiter;

    /** Public: the website calls this on each page change. */
    @PostMapping("/api/public/visit")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void visit(@Valid @RequestBody VisitRequest request, HttpServletRequest http) {
        String ip = ClientIp.of(http);
        ipLimiter.acquire(Action.VISIT, ip);
        visitService.record(request.path(), ip, http.getHeader(HttpHeaders.USER_AGENT));
    }

    @GetMapping("/api/admin/visits")
    public VisitService.VisitStats stats(@AuthenticationPrincipal AuthUser user, @RequestParam(defaultValue = "30") int days) {
        return visitService.stats(user.id(), days);
    }
}
