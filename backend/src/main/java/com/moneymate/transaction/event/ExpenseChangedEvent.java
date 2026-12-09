package com.moneymate.transaction.event;

import java.time.LocalDate;

/** Published after an expense is saved, so budgets can check their limits without the modules depending on each other. */
public record ExpenseChangedEvent(Long userId, LocalDate transactionDate) {
}
