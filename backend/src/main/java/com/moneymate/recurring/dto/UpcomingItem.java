package com.moneymate.recurring.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** One due date of an active rule. A date in the past means an unpaid REMIND_ONLY bill. */
public record UpcomingItem(Long ruleId, String description, String categoryName, String type, String mode,
                           BigDecimal amount, String currencyCode, LocalDate dueDate) {
}
