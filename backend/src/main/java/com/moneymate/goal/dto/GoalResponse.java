package com.moneymate.goal.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** Amounts are in the user's base currency. monthlyNeeded is null without a future target date or once the goal is reached. */
public record GoalResponse(Long id, String name, BigDecimal targetAmount, LocalDate targetDate, String icon, String color,
                           String status, Instant completedAt, BigDecimal savedAmount, BigDecimal progressPercent,
                           BigDecimal monthlyNeeded) {
}
