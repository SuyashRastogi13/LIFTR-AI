package com.liftr.suggestion;

import com.liftr.common.security.AuthUser;
import com.liftr.suggestion.SuggestionDtos.AdminSuggestion;
import com.liftr.suggestion.SuggestionDtos.MySuggestion;
import com.liftr.suggestion.SuggestionDtos.SuggestionRequest;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Suggestions")
@RestController
@RequiredArgsConstructor
public class SuggestionController {

    private final SuggestionService suggestionService;

    @PostMapping("/api/suggestions")
    @ResponseStatus(HttpStatus.CREATED)
    public MySuggestion create(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody SuggestionRequest request) {
        return suggestionService.create(user.id(), request);
    }

    @GetMapping("/api/suggestions/mine")
    public List<MySuggestion> mine(@AuthenticationPrincipal AuthUser user) {
        return suggestionService.mine(user.id());
    }

    /** Admins only (SecurityConfig requires ADMIN for /api/admin/**, and the service checks the database). */
    @GetMapping("/api/admin/suggestions")
    public List<AdminSuggestion> all(@AuthenticationPrincipal AuthUser user) {
        return suggestionService.all(user.id());
    }

    @DeleteMapping("/api/admin/suggestions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        suggestionService.delete(user.id(), id);
    }
}
