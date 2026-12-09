package com.moneymate.dashboard.dto;

import java.math.BigDecimal;

/** Expense with this tag, in base currency. A transaction with several tags counts once for each, so rows do not add up to the total. */
public record TagBreakdownItem(Long tagId, String name, String color, BigDecimal amount) {
}
