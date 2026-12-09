package com.moneymate.recurring.controller;

import com.moneymate.recurring.dto.PayRequest;
import com.moneymate.recurring.dto.RecurringRuleRequest;
import com.moneymate.recurring.dto.RecurringRuleResponse;
import com.moneymate.recurring.dto.UpcomingItem;
import com.moneymate.recurring.service.RecurringService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The user id always comes from the verified JWT ("sub"), never from the request. */
@RestController
@RequestMapping("/api/recurring")
public class RecurringController {

    private final RecurringService recurringService;

    public RecurringController(RecurringService recurringService) {
        this.recurringService = recurringService;
    }

    @GetMapping
    public List<RecurringRuleResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return recurringService.list(userId(jwt));
    }

    @GetMapping("/upcoming")
    public List<UpcomingItem> upcoming(@AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "30") int days) {
        return recurringService.upcoming(userId(jwt), days);
    }

    @PostMapping
    public ResponseEntity<RecurringRuleResponse> create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody RecurringRuleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(recurringService.create(userId(jwt), request));
    }

    @PutMapping("/{id}")
    public RecurringRuleResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @Valid @RequestBody RecurringRuleRequest request) {
        return recurringService.update(userId(jwt), id, request);
    }

    @PatchMapping("/{id}/pause")
    public RecurringRuleResponse pause(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return recurringService.pause(userId(jwt), id);
    }

    @PatchMapping("/{id}/resume")
    public RecurringRuleResponse resume(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return recurringService.resume(userId(jwt), id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        recurringService.delete(userId(jwt), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/pay")
    public RecurringRuleResponse pay(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @Valid @RequestBody PayRequest request) {
        return recurringService.pay(userId(jwt), id, request);
    }

    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
