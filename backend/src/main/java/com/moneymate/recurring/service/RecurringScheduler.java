package com.moneymate.recurring.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Safe to run any number of times: a rule never gets two transactions for the same date, and a reminder is sent once
 * per due date. The AUTO_ADD job runs every hour, so a server that was down at night catches up shortly after it starts.
 */
@Component
public class RecurringScheduler {

    private static final Logger log = LoggerFactory.getLogger(RecurringScheduler.class);
    private static final String ZONE = "Asia/Kolkata";

    private final RecurringService recurringService;

    public RecurringScheduler(RecurringService recurringService) {
        this.recurringService = recurringService;
    }

    @Scheduled(cron = "0 30 * * * *", zone = ZONE)
    public void addDueTransactions() {
        for (Long ruleId : recurringService.dueAutoRuleIds()) {
            try {
                recurringService.processRule(ruleId);
            } catch (Exception e) {
                log.warn("Recurring rule {} failed: {}", ruleId, e.getMessage());
            }
        }
    }

    @Scheduled(cron = "0 0 8 * * *", zone = ZONE)
    public void sendBillReminders() {
        try {
            recurringService.sendReminders();
        } catch (Exception e) {
            log.warn("Bill reminders failed: {}", e.getMessage());
        }
    }
}
