package com.moneymate.report.controller;

import com.moneymate.dashboard.dto.CategoryBreakdownItem;
import com.moneymate.dashboard.dto.TagBreakdownItem;
import com.moneymate.report.dto.MonthlyReport;
import com.moneymate.report.dto.YearlyReport;
import com.moneymate.report.service.ReportService;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The user id always comes from the verified JWT ("sub"), never from the request. */
@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/monthly")
    public MonthlyReport monthly(@AuthenticationPrincipal Jwt jwt, @RequestParam(required = false) Integer month,
                                 @RequestParam(required = false) Integer year) {
        return reportService.monthly(userId(jwt), month, year);
    }

    @GetMapping("/yearly")
    public YearlyReport yearly(@AuthenticationPrincipal Jwt jwt, @RequestParam(required = false) Integer year) {
        return reportService.yearly(userId(jwt), year);
    }

    @GetMapping("/categories")
    public List<CategoryBreakdownItem> categories(@AuthenticationPrincipal Jwt jwt,
                                                  @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                                  @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                                  @RequestParam(required = false) String type) {
        return reportService.categories(userId(jwt), from, to, type);
    }

    @GetMapping("/tags")
    public List<TagBreakdownItem> tags(@AuthenticationPrincipal Jwt jwt,
                                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportService.tags(userId(jwt), from, to);
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@AuthenticationPrincipal Jwt jwt,
                                         @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                         @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        byte[] csv = reportService.exportCsv(userId(jwt), from, to);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("moneymate-" + from + "-to-" + to + ".csv").build().toString())
                .contentType(new MediaType("text", "csv", java.nio.charset.StandardCharsets.UTF_8))
                .body(csv);
    }

    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
