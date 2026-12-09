package com.moneymate.goal.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Used for both deposit and withdraw. The date defaults to today. */
public record ContributionRequest(
        @NotNull(message = "Amount is required") @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
        @Digits(integer = 15, fraction = 4, message = "Amount can have at most 4 decimal places") BigDecimal amount,
        LocalDate transactionDate,
        @Size(max = 500, message = "Description can be at most 500 characters") String description) {
}
