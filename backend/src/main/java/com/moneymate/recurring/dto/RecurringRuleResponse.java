package com.moneymate.recurring.dto;

import com.moneymate.category.entity.Category;
import com.moneymate.recurring.entity.RecurringRule;
import java.math.BigDecimal;
import java.time.LocalDate;

public record RecurringRuleResponse(Long id, String type, CategoryRef category, String currencyCode, BigDecimal amount,
                                    String description, String mode, String frequency, int intervalCount, Integer dayOfMonth,
                                    LocalDate startDate, LocalDate endDate, LocalDate nextRunDate, int remindDaysBefore,
                                    boolean isActive) {

    public record CategoryRef(Long id, String name) {}

    public static RecurringRuleResponse from(RecurringRule r, Category category) {
        return new RecurringRuleResponse(r.getId(), r.getType(), new CategoryRef(category.getId(), category.getName()),
                r.getCurrencyCode(), r.getAmount(), r.getDescription(), r.getMode(), r.getFrequency(), r.getIntervalCount(),
                r.getDayOfMonth() == null ? null : r.getDayOfMonth().intValue(), r.getStartDate(), r.getEndDate(),
                r.getNextRunDate(), r.getRemindDaysBefore(), r.isActive());
    }
}
