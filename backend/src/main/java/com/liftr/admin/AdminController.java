package com.liftr.admin;

import com.liftr.admin.dto.AdminDtos.AdminUserResponse;
import com.liftr.admin.dto.AdminDtos.FoodRequest;
import com.liftr.admin.dto.AdminDtos.RoleRequest;
import com.liftr.admin.dto.AdminDtos.StatsResponse;
import com.liftr.common.security.AuthUser;
import com.liftr.nutrition.dto.FoodResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Admin-only endpoints (SecurityConfig requires the ADMIN role for /api/admin/**). */
@Tag(name = "Admin")
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/stats")
    public StatsResponse stats(@AuthenticationPrincipal AuthUser user) {
        return adminService.stats(user.id());
    }

    @GetMapping("/users")
    public List<AdminUserResponse> users(@AuthenticationPrincipal AuthUser user) {
        return adminService.users(user.id());
    }

    @PutMapping("/users/{id}/role")
    public AdminUserResponse setRole(@AuthenticationPrincipal AuthUser user, @PathVariable Long id,
                                     @Valid @RequestBody RoleRequest req) {
        return adminService.setRole(user.id(), id, req.role());
    }

    @GetMapping("/foods")
    public List<FoodResponse> foods(@AuthenticationPrincipal AuthUser user,
                                    @RequestParam(required = false) String query) {
        return adminService.foods(user.id(), query);
    }

    @PostMapping("/foods")
    @ResponseStatus(HttpStatus.CREATED)
    public FoodResponse createFood(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody FoodRequest req) {
        return adminService.createFood(user.id(), req);
    }

    @PutMapping("/foods/{id}")
    public FoodResponse updateFood(@AuthenticationPrincipal AuthUser user, @PathVariable Long id,
                                   @Valid @RequestBody FoodRequest req) {
        return adminService.updateFood(user.id(), id, req);
    }

    @DeleteMapping("/foods/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteFood(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        adminService.deleteFood(user.id(), id);
    }
}
