package com.moneymate.budget.dto;

import java.math.BigDecimal;

/** All amounts are in the user's base currency, at current rates. usagePercent can be above 100. */
public record BudgetResponse(Long id, Long categoryId, String categoryName, BigDecimal amount, int month, int year,
                             BigDecimal spent, BigDecimal remaining, BigDecimal usagePercent) {
}
