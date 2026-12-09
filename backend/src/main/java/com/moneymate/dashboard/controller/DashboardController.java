package com.moneymate.dashboard.controller;

import com.moneymate.dashboard.dto.CategoryBreakdownItem;
import com.moneymate.dashboard.dto.SummaryResponse;
import com.moneymate.dashboard.dto.TrendPoint;
import com.moneymate.dashboard.service.DashboardService;
import com.moneymate.transaction.dto.TransactionResponse;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The user id always comes from the verified JWT ("sub"), never from the request. */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/summary")
    public SummaryResponse summary(@AuthenticationPrincipal Jwt jwt, @RequestParam(required = false) Integer month,
                                   @RequestParam(required = false) Integer year) {
        return dashboardService.summary(userId(jwt), month, year);
    }

    @GetMapping("/trends")
    public List<TrendPoint> trends(@AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "6") int months) {
        return dashboardService.trends(userId(jwt), months);
    }

    @GetMapping("/category-breakdown")
    public List<CategoryBreakdownItem> categoryBreakdown(@AuthenticationPrincipal Jwt jwt, @RequestParam(required = false) Integer month,
                                                         @RequestParam(required = false) Integer year) {
        return dashboardService.categoryBreakdown(userId(jwt), month, year);
    }

    @GetMapping("/recent")
    public List<TransactionResponse> recent(@AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "5") int limit) {
        return dashboardService.recent(userId(jwt), limit);
    }

    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
