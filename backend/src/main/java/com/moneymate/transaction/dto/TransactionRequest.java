package com.moneymate.transaction.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** tagIds: empty list = no tags, missing (null) = leave the tags as they are (on update). */
public record TransactionRequest(
        @NotBlank(message = "Type is required") @Pattern(regexp = "^(INCOME|EXPENSE)$", message = "Type must be INCOME or EXPENSE") String type,
        @NotNull(message = "Category is required") Long categoryId,
        @NotBlank(message = "Currency is required") @Pattern(regexp = "^[A-Z]{3}$", message = "Use a 3-letter currency code") String currencyCode,
        @NotNull(message = "Amount is required") @DecimalMin(value = "0.0001", message = "Amount must be greater than zero")
        @Digits(integer = 15, fraction = 4, message = "Amount can have at most 4 decimal places") BigDecimal amount,
        @NotNull(message = "Date is required") LocalDate transactionDate,
        @Size(max = 500, message = "Description can be at most 500 characters") String description,
        List<Long> tagIds) {
}
