package com.moneymate.goal.controller;

import com.moneymate.goal.dto.ContributionRequest;
import com.moneymate.goal.dto.GoalDetailResponse;
import com.moneymate.goal.dto.GoalRequest;
import com.moneymate.goal.dto.GoalResponse;
import com.moneymate.goal.service.GoalService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The user id always comes from the verified JWT ("sub"), never from the request. */
@RestController
@RequestMapping("/api/goals")
public class GoalController {

    private final GoalService goalService;

    public GoalController(GoalService goalService) {
        this.goalService = goalService;
    }

    @GetMapping
    public List<GoalResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return goalService.list(userId(jwt));
    }

    @GetMapping("/{id}")
    public GoalDetailResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return goalService.get(userId(jwt), id);
    }

    @PostMapping
    public ResponseEntity<GoalResponse> create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody GoalRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(goalService.create(userId(jwt), request));
    }

    @PutMapping("/{id}")
    public GoalResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @Valid @RequestBody GoalRequest request) {
        return goalService.update(userId(jwt), id, request);
    }

    @PostMapping("/{id}/deposit")
    public GoalResponse deposit(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @Valid @RequestBody ContributionRequest request) {
        return goalService.deposit(userId(jwt), id, request);
    }

    @PostMapping("/{id}/withdraw")
    public GoalResponse withdraw(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @Valid @RequestBody ContributionRequest request) {
        return goalService.withdraw(userId(jwt), id, request);
    }

    @PatchMapping("/{id}/archive")
    public GoalResponse archive(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return goalService.archive(userId(jwt), id);
    }

    @PatchMapping("/{id}/restore")
    public GoalResponse restore(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return goalService.restore(userId(jwt), id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        goalService.delete(userId(jwt), id);
        return ResponseEntity.noContent().build();
    }

    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
