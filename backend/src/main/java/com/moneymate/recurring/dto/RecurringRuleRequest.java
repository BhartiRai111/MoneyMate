package com.moneymate.recurring.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/** amount is required for AUTO_ADD and optional for REMIND_ONLY (variable bills). dayOfMonth is only used by MONTHLY. */
public record RecurringRuleRequest(
        @NotBlank(message = "Type is required") @Pattern(regexp = "^(INCOME|EXPENSE)$", message = "Type must be INCOME or EXPENSE") String type,
        @NotNull(message = "Category is required") Long categoryId,
        @NotBlank(message = "Currency is required") @Pattern(regexp = "^[A-Z]{3}$", message = "Use a 3-letter currency code") String currencyCode,
        @DecimalMin(value = "0.0001", message = "Amount must be greater than zero")
        @Digits(integer = 15, fraction = 4, message = "Amount can have at most 4 decimal places") BigDecimal amount,
        @Size(max = 500, message = "Description can be at most 500 characters") String description,
        @NotBlank(message = "Mode is required") @Pattern(regexp = "^(AUTO_ADD|REMIND_ONLY)$", message = "Mode must be AUTO_ADD or REMIND_ONLY") String mode,
        @NotBlank(message = "Frequency is required") @Pattern(regexp = "^(DAILY|WEEKLY|MONTHLY|YEARLY)$", message = "Choose daily, weekly, monthly or yearly") String frequency,
        @NotNull(message = "Interval is required") @Min(value = 1, message = "Interval must be 1-12") @Max(value = 12, message = "Interval must be 1-12") Integer intervalCount,
        @Min(value = 1, message = "Day must be 1-31") @Max(value = 31, message = "Day must be 1-31") Integer dayOfMonth,
        @NotNull(message = "Start date is required") LocalDate startDate,
        LocalDate endDate,
        @NotNull(message = "Reminder days are required") @Min(value = 0, message = "Reminder days must be 0-30") @Max(value = 30, message = "Reminder days must be 0-30") Integer remindDaysBefore) {
}
