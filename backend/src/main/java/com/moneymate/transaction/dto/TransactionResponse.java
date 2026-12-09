package com.moneymate.transaction.dto;

import com.moneymate.category.entity.Category;
import com.moneymate.transaction.entity.Transaction;
import java.math.BigDecimal;
import java.time.LocalDate;

public record TransactionResponse(Long id, String type, BigDecimal amount, String currencyCode, CategoryRef category,
                                  String source, LocalDate transactionDate, String description) {

    public record CategoryRef(Long id, String name) {}

    public static TransactionResponse from(Transaction t, Category category) {
        return new TransactionResponse(t.getId(), t.getType(), t.getAmount(), t.getCurrencyCode(),
                new CategoryRef(category.getId(), category.getName()), t.getSource(), t.getTransactionDate(), t.getDescription());
    }
}
