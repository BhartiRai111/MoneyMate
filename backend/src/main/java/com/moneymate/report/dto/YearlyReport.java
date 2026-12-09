package com.moneymate.report.dto;

import com.moneymate.dashboard.dto.TrendPoint;
import java.math.BigDecimal;
import java.util.List;

/** Twelve months, in base currency at current rates. savingsRate is a percentage, null when there is no income. */
public record YearlyReport(int year, String baseCurrency, List<TrendPoint> months, BigDecimal totalIncome,
                           BigDecimal totalExpense, BigDecimal savingsRate) {
}
