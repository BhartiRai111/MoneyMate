package com.moneymate.report.dto;

import com.moneymate.dashboard.dto.CategoryBreakdownItem;
import com.moneymate.dashboard.dto.SummaryResponse;
import java.util.List;

public record MonthlyReport(SummaryResponse summary, List<CategoryBreakdownItem> expenseByCategory,
                            List<CategoryBreakdownItem> incomeByCategory) {
}
