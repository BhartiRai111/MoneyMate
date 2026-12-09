package com.moneymate.report.service;

import com.moneymate.common.exception.ApiException;
import com.moneymate.currency.service.ExchangeRateService;
import com.moneymate.dashboard.dto.CategoryBreakdownItem;
import com.moneymate.dashboard.dto.SummaryResponse;
import com.moneymate.dashboard.dto.TagBreakdownItem;
import com.moneymate.dashboard.dto.TrendPoint;
import com.moneymate.dashboard.service.DashboardService;
import com.moneymate.report.dto.MonthlyReport;
import com.moneymate.report.dto.YearlyReport;
import com.moneymate.transaction.dto.TransactionResponse;
import com.moneymate.transaction.service.TransactionService;
import java.math.BigDecimal;
import java.math.MathContext;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.Year;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reports reuse the dashboard calculations, so the numbers on both screens always agree. */
@Service
public class ReportService {

    private static final long MAX_RANGE_DAYS = 366L * 5;
    private static final String CSV_HEADER = "Date,Type,Category,Amount,Currency,Description,Tags,Source\r\n";

    private final DashboardService dashboardService;
    private final TransactionService transactionService;

    public ReportService(DashboardService dashboardService, TransactionService transactionService) {
        this.dashboardService = dashboardService;
        this.transactionService = transactionService;
    }

    @Transactional(readOnly = true)
    public MonthlyReport monthly(Long userId, Integer month, Integer year) {
        SummaryResponse summary = dashboardService.summary(userId, month, year);
        YearMonth ym = YearMonth.of(summary.year(), summary.month());
        return new MonthlyReport(summary,
                dashboardService.breakdown(userId, "EXPENSE", ym.atDay(1), ym.atEndOfMonth()),
                dashboardService.breakdown(userId, "INCOME", ym.atDay(1), ym.atEndOfMonth()));
    }

    @Transactional(readOnly = true)
    public YearlyReport yearly(Long userId, Integer yearInput) {
        int year = yearInput == null ? Year.now().getValue() : yearInput;
        if (year < 2000 || year > 2100) {
            throw ApiException.badRequest("INVALID_PERIOD", "Give a valid year.");
        }
        List<TrendPoint> months = dashboardService.monthlyTrend(userId, YearMonth.of(year, 1), YearMonth.of(year, 12));
        BigDecimal income = months.stream().map(TrendPoint::income).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal expense = months.stream().map(TrendPoint::expense).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal savingsRate = income.signum() == 0 ? null
                : ExchangeRateService.round(income.subtract(expense).multiply(BigDecimal.valueOf(100)).divide(income, new MathContext(20)), 1);
        return new YearlyReport(year, dashboardService.baseCurrency(userId), months, income, expense, savingsRate);
    }

    /** Category totals between two dates; type is EXPENSE (default) or INCOME. */
    @Transactional(readOnly = true)
    public List<CategoryBreakdownItem> categories(Long userId, LocalDate from, LocalDate to, String type) {
        checkRange(from, to);
        String categoryType = type == null || type.isBlank() ? "EXPENSE" : type;
        if (!categoryType.equals("EXPENSE") && !categoryType.equals("INCOME")) {
            throw ApiException.badRequest("INVALID_TYPE", "Type must be INCOME or EXPENSE.");
        }
        return dashboardService.breakdown(userId, categoryType, from, to);
    }

    /** Expense per tag between two dates (a transaction with several tags counts for each of them). */
    @Transactional(readOnly = true)
    public List<TagBreakdownItem> tags(Long userId, LocalDate from, LocalDate to) {
        checkRange(from, to);
        return dashboardService.tagBreakdown(userId, from, to);
    }

    /** Transactions in their original currency (nothing is converted), as UTF-8 CSV with a byte-order mark for Excel. */
    @Transactional(readOnly = true)
    public byte[] exportCsv(Long userId, LocalDate from, LocalDate to) {
        checkRange(from, to);
        StringBuilder csv = new StringBuilder("﻿").append(CSV_HEADER);
        for (TransactionResponse t : transactionService.listForExport(userId, from, to)) {
            csv.append(t.transactionDate()).append(',')
                    .append(t.type()).append(',')
                    .append(cell(t.category().name())).append(',')
                    .append(t.amount().stripTrailingZeros().toPlainString()).append(',')
                    .append(t.currencyCode()).append(',')
                    .append(cell(t.description())).append(',')
                    .append(cell(t.tags().stream().map(tag -> tag.name()).collect(java.util.stream.Collectors.joining("; ")))).append(',')
                    .append(t.source()).append("\r\n");
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static void checkRange(LocalDate from, LocalDate to) {
        if (from == null || to == null || to.isBefore(from)) {
            throw ApiException.badRequest("INVALID_PERIOD", "Give a start date and an end date that is not before it.");
        }
        if (ChronoUnit.DAYS.between(from, to) > MAX_RANGE_DAYS) {
            throw ApiException.badRequest("RANGE_TOO_LONG", "Choose a range of at most 5 years.");
        }
    }

    /**
     * Quotes the text for CSV. A text that starts with = + - or @ would be run as a formula by Excel, so it gets a
     * leading apostrophe (descriptions are typed by users or imported from bank statements).
     */
    private static String cell(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        String text = value;
        char first = text.charAt(0);
        if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
            text = "'" + text;
        }
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }
}
