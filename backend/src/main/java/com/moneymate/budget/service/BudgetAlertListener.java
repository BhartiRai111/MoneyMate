package com.moneymate.budget.service;

import com.moneymate.transaction.event.ExpenseChangedEvent;
import java.time.YearMonth;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Runs after the expense is committed, in its own transaction. A failure here must never break saving the expense. */
@Component
public class BudgetAlertListener {

    private static final Logger log = LoggerFactory.getLogger(BudgetAlertListener.class);

    private final BudgetService budgetService;

    public BudgetAlertListener(BudgetService budgetService) {
        this.budgetService = budgetService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onExpenseChanged(ExpenseChangedEvent event) {
        try {
            budgetService.checkAlerts(event.userId(), YearMonth.from(event.transactionDate()));
        } catch (Exception e) {
            log.warn("Budget alert check failed for user {}: {}", event.userId(), e.getMessage());
        }
    }
}
