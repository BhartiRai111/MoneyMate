package com.moneymate.recurring.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Used for REMIND_ONLY bills: the real amount of this month's bill and the day it was paid (default today). */
public record PayRequest(
        @NotNull(message = "Amount is required") @DecimalMin(value = "0.0001", message = "Amount must be greater than zero")
        @Digits(integer = 15, fraction = 4, message = "Amount can have at most 4 decimal places") BigDecimal amount,
        LocalDate transactionDate) {
}
