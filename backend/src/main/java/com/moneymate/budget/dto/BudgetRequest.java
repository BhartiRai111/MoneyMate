package com.moneymate.budget.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/** categoryId empty = the overall monthly budget. Month and year are only used when creating. */
public record BudgetRequest(
        Long categoryId,
        @NotNull(message = "Amount is required") @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
        @Digits(integer = 15, fraction = 4, message = "Amount can have at most 4 decimal places") BigDecimal amount,
        @Min(value = 1, message = "Month must be 1-12") @Max(value = 12, message = "Month must be 1-12") Integer month,
        @Min(value = 2000, message = "Enter a valid year") @Max(value = 2100, message = "Enter a valid year") Integer year) {
}
