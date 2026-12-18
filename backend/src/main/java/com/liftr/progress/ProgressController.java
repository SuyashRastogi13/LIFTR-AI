package com.liftr.progress;

import com.liftr.common.security.AuthUser;
import com.liftr.common.web.ClientZone;
import com.liftr.progress.dto.ProgressHistoryResponse;
import com.liftr.progress.dto.ProgressRequest;
import com.liftr.progress.dto.ProgressResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.ZoneId;

@Tag(name = "Progress")
@RestController
@RequestMapping("/api/progress")
@RequiredArgsConstructor
public class ProgressController {

    private final ProgressService progressService;
    private final com.liftr.progress.compare.CompareService compareService;

    /** Two periods side by side, e.g. ?aFrom=2026-11-01&aTo=2026-11-30&bFrom=2026-12-01&bTo=2026-12-18 */
    @GetMapping("/compare")
    public com.liftr.progress.compare.CompareDtos.CompareResponse compare(
            @AuthenticationPrincipal AuthUser user, @ClientZone ZoneId zone,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate aFrom,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate aTo,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bFrom,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bTo) {
        return compareService.compare(user.id(), aFrom, aTo, bFrom, bTo, zone);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProgressResponse create(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody ProgressRequest request) {
        return progressService.create(user.id(), request);
    }

    @PutMapping("/{id}")
    public ProgressResponse update(@AuthenticationPrincipal AuthUser user, @PathVariable Long id,
                                   @Valid @RequestBody ProgressRequest request) {
        return progressService.update(user.id(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        progressService.delete(user.id(), id);
    }

    /** ?range=WEEK | MONTH | QUARTER | ALL */
    @GetMapping("/history")
    public ProgressHistoryResponse history(@AuthenticationPrincipal AuthUser user, @ClientZone ZoneId zone,
                                           @RequestParam(defaultValue = "MONTH") ProgressRange range) {
        return progressService.history(user.id(), range, LocalDate.now(zone));
    }
}
