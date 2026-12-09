package com.moneymate.goal.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/** The target amount is in the user's base currency. */
public record GoalRequest(
        @NotBlank(message = "Name is required") @Size(max = 100, message = "Name can be at most 100 characters") String name,
        @NotNull(message = "Target amount is required") @DecimalMin(value = "0.01", message = "Target must be greater than zero")
        @Digits(integer = 15, fraction = 4, message = "Amount can have at most 4 decimal places") BigDecimal targetAmount,
        LocalDate targetDate,
        @Size(max = 50, message = "Icon can be at most 50 characters") String icon,
        @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "Color must look like #1A2B3C") String color) {
}
