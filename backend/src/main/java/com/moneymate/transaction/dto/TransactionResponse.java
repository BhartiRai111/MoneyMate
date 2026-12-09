package com.moneymate.transaction.dto;

import com.moneymate.category.entity.Category;
import com.moneymate.tag.entity.Tag;
import com.moneymate.transaction.entity.Transaction;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** goalId is set for money moved into or out of a savings goal (the goal name comes from the goals list). */
public record TransactionResponse(Long id, String type, BigDecimal amount, String currencyCode, CategoryRef category,
                                  List<TagRef> tags, Long goalId, String source, LocalDate transactionDate, String description) {

    public record CategoryRef(Long id, String name) {}

    public record TagRef(Long id, String name, String color) {}

    public static TransactionResponse from(Transaction t, Category category, List<Tag> tags) {
        return new TransactionResponse(t.getId(), t.getType(), t.getAmount(), t.getCurrencyCode(),
                new CategoryRef(category.getId(), category.getName()),
                tags.stream().map(tag -> new TagRef(tag.getId(), tag.getName(), tag.getColor())).toList(),
                t.getGoalId(), t.getSource(), t.getTransactionDate(), t.getDescription());
    }
}
