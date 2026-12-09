package com.moneymate.recurring.service;

import com.moneymate.category.entity.Category;
import com.moneymate.category.service.CategoryService;
import com.moneymate.common.exception.ApiException;
import com.moneymate.currency.repository.CurrencyRepository;
import com.moneymate.notification.entity.Notification;
import com.moneymate.notification.service.NotificationService;
import com.moneymate.recurring.dto.PayRequest;
import com.moneymate.recurring.dto.RecurringRuleRequest;
import com.moneymate.recurring.dto.RecurringRuleResponse;
import com.moneymate.recurring.dto.UpcomingItem;
import com.moneymate.recurring.entity.RecurringRule;
import com.moneymate.recurring.repository.RecurringRuleRepository;
import com.moneymate.transaction.service.TransactionService;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * AUTO_ADD rules create their transaction on the due date, REMIND_ONLY rules only send a reminder and wait for the user
 * to pay the bill. Dates before today are never back-filled when a rule is created, edited or resumed.
 */
@Service
public class RecurringService {

    /** "Today" for due dates. The app is built for IST users; per-user time zones are a later improvement. */
    public static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");
    private static final int REMINDER_LOOKAHEAD_DAYS = 30;
    private static final int MAX_UPCOMING_PER_RULE = 10;

    private final RecurringRuleRepository ruleRepository;
    private final CategoryService categoryService;
    private final TransactionService transactionService;
    private final NotificationService notificationService;
    private final CurrencyRepository currencyRepository;

    public RecurringService(RecurringRuleRepository ruleRepository, CategoryService categoryService,
                            TransactionService transactionService, NotificationService notificationService,
                            CurrencyRepository currencyRepository) {
        this.ruleRepository = ruleRepository;
        this.categoryService = categoryService;
        this.transactionService = transactionService;
        this.notificationService = notificationService;
        this.currencyRepository = currencyRepository;
    }

    @Transactional(readOnly = true)
    public List<RecurringRuleResponse> list(Long userId) {
        List<RecurringRule> rules = ruleRepository.findByUserIdOrderByNextRunDateAscIdAsc(userId);
        Map<Long, Category> categories = categories(userId, rules);
        return rules.stream().map(r -> RecurringRuleResponse.from(r, categories.get(r.getCategoryId()))).toList();
    }

    @Transactional(readOnly = true)
    public List<UpcomingItem> upcoming(Long userId, int days) {
        LocalDate today = today();
        LocalDate until = today.plusDays(Math.min(Math.max(days, 1), 365));
        List<RecurringRule> rules = ruleRepository.findByUserIdAndActiveTrue(userId);
        Map<Long, Category> categories = categories(userId, rules);

        List<UpcomingItem> items = new ArrayList<>();
        for (RecurringRule r : rules) {
            LocalDate due = r.getNextRunDate();
            for (int i = 0; i < MAX_UPCOMING_PER_RULE && !due.isAfter(until); i++) {
                if (r.getEndDate() != null && due.isAfter(r.getEndDate())) {
                    break;
                }
                // An AUTO_ADD date in the past is about to be added by the job, only unpaid bills stay visible.
                if (!due.isBefore(today) || RecurringRule.REMIND_ONLY.equals(r.getMode())) {
                    items.add(new UpcomingItem(r.getId(), r.getDescription(), categories.get(r.getCategoryId()).getName(),
                            r.getType(), r.getMode(), r.getAmount(), r.getCurrencyCode(), due));
                }
                due = RecurrenceSchedule.next(due, r.getFrequency(), r.getIntervalCount(), r.anchorDay());
            }
        }
        items.sort(Comparator.comparing(UpcomingItem::dueDate).thenComparing(UpcomingItem::ruleId));
        return items;
    }

    @Transactional
    public RecurringRuleResponse create(Long userId, RecurringRuleRequest request) {
        Category category = check(userId, request, null);
        RecurringRule rule = new RecurringRule();
        rule.setUserId(userId);
        apply(rule, request);
        rule.setNextRunDate(firstDate(rule, request));
        ruleRepository.save(rule);
        runDue(rule, today());
        return RecurringRuleResponse.from(rule, category);
    }

    @Transactional
    public RecurringRuleResponse update(Long userId, Long id, RecurringRuleRequest request) {
        RecurringRule rule = load(userId, id);
        Category category = check(userId, request, rule);
        boolean sameSchedule = rule.getFrequency().equals(request.frequency())
                && rule.getIntervalCount() == request.intervalCount()
                && Objects.equals(rule.getDayOfMonth() == null ? null : rule.getDayOfMonth().intValue(), monthlyDay(request))
                && rule.getStartDate().equals(request.startDate());
        LocalDate previousNext = rule.getNextRunDate();
        apply(rule, request);
        // An unchanged schedule keeps its place (an unpaid bill stays due); a changed one starts again from today.
        rule.setNextRunDate(sameSchedule ? previousNext : firstDate(rule, request));
        if (rule.getEndDate() != null && rule.getNextRunDate().isAfter(rule.getEndDate())) {
            throw ApiException.badRequest("INVALID_END_DATE", "The end date is before the next due date.");
        }
        return RecurringRuleResponse.from(rule, category);
    }

    @Transactional
    public RecurringRuleResponse pause(Long userId, Long id) {
        RecurringRule rule = load(userId, id);
        rule.setActive(false);
        return respond(userId, rule);
    }

    /** Resuming skips the dates missed while paused instead of adding them all at once. */
    @Transactional
    public RecurringRuleResponse resume(Long userId, Long id) {
        RecurringRule rule = load(userId, id);
        LocalDate date = RecurrenceSchedule.firstOnOrAfter(rule.getNextRunDate(), rule.getFrequency(),
                rule.getIntervalCount(), rule.anchorDay(), today());
        if (rule.getEndDate() != null && date.isAfter(rule.getEndDate())) {
            throw ApiException.badRequest("RULE_ENDED", "This rule has already ended.");
        }
        rule.setNextRunDate(date);
        rule.setActive(true);
        runDue(rule, today());
        return respond(userId, rule);
    }

    /** Deleting a rule keeps the transactions it already created (the database sets their rule reference to empty). */
    @Transactional
    public void delete(Long userId, Long id) {
        ruleRepository.delete(load(userId, id));
    }

    /** One-click "I paid this bill" for a REMIND_ONLY rule: adds the transaction and moves to the next due date. */
    @Transactional
    public RecurringRuleResponse pay(Long userId, Long id, PayRequest request) {
        RecurringRule rule = load(userId, id);
        if (!RecurringRule.REMIND_ONLY.equals(rule.getMode())) {
            throw ApiException.badRequest("NOT_A_REMINDER", "Only reminder rules are paid by hand.");
        }
        LocalDate date = request.transactionDate() != null ? request.transactionDate() : today();
        boolean created = transactionService.createFromRule(userId, rule.getId(), rule.getType(), rule.getCategoryId(),
                rule.getCurrencyCode(), request.amount(), date, rule.getDescription());
        if (!created) {
            throw ApiException.conflict("ALREADY_PAID", "This bill already has a transaction on that date.");
        }
        advance(rule);
        return respond(userId, rule);
    }

    // ---- scheduled work (called by RecurringScheduler) ----

    @Transactional(readOnly = true)
    public List<Long> dueAutoRuleIds() {
        return ruleRepository.findByActiveTrueAndModeAndNextRunDateLessThanEqual(RecurringRule.AUTO_ADD, today())
                .stream().map(RecurringRule::getId).toList();
    }

    /** Adds every due transaction of one rule (also the days missed while the server was down). One rule per transaction. */
    @Transactional
    public void processRule(Long ruleId) {
        ruleRepository.findById(ruleId).filter(RecurringRule::isActive).ifPresent(r -> runDue(r, today()));
    }

    /** One BILL_REMINDER per due date, sent from `remindDaysBefore` days before it. */
    @Transactional
    public void sendReminders() {
        LocalDate today = today();
        for (RecurringRule r : ruleRepository.findByActiveTrueAndModeAndNextRunDateLessThanEqual(
                RecurringRule.REMIND_ONLY, today.plusDays(REMINDER_LOOKAHEAD_DAYS))) {
            LocalDate due = r.getNextRunDate();
            boolean ended = r.getEndDate() != null && due.isAfter(r.getEndDate());
            if (ended || due.equals(r.getLastRemindedFor()) || today.isBefore(due.minusDays(r.getRemindDaysBefore()))) {
                continue;
            }
            String what = r.getDescription() == null || r.getDescription().isBlank() ? "Bill" : r.getDescription();
            notificationService.create(r.getUserId(), Notification.BILL_REMINDER, what + " is due on " + due,
                    "Add the amount once you have paid it.", r.getId());
            r.setLastRemindedFor(due);
        }
    }

    // ---- helpers ----

    private void runDue(RecurringRule rule, LocalDate today) {
        if (!RecurringRule.AUTO_ADD.equals(rule.getMode())) {
            return;
        }
        while (rule.isActive() && !rule.getNextRunDate().isAfter(today)) {
            LocalDate due = rule.getNextRunDate();
            boolean created = transactionService.createFromRule(rule.getUserId(), rule.getId(), rule.getType(),
                    rule.getCategoryId(), rule.getCurrencyCode(), rule.getAmount(), due, rule.getDescription());
            if (created) {
                String what = rule.getDescription() == null || rule.getDescription().isBlank() ? "Recurring transaction" : rule.getDescription();
                notificationService.create(rule.getUserId(), Notification.RECURRING_ADDED, what + " added",
                        "Added " + rule.getAmount().stripTrailingZeros().toPlainString() + " " + rule.getCurrencyCode() + " for " + due + ".",
                        rule.getId());
            }
            advance(rule);
        }
    }

    /** Moves to the next due date; a rule past its end date is switched off. */
    private void advance(RecurringRule rule) {
        rule.setNextRunDate(RecurrenceSchedule.next(rule.getNextRunDate(), rule.getFrequency(), rule.getIntervalCount(), rule.anchorDay()));
        if (rule.getEndDate() != null && rule.getNextRunDate().isAfter(rule.getEndDate())) {
            rule.setActive(false);
        }
    }

    private LocalDate firstDate(RecurringRule rule, RecurringRuleRequest request) {
        LocalDate first = RecurrenceSchedule.firstOnOrAfter(request.startDate(), request.frequency(),
                request.intervalCount(), rule.anchorDay(), today());
        if (request.endDate() != null && first.isAfter(request.endDate())) {
            throw ApiException.badRequest("INVALID_END_DATE", "The end date is before the first due date.");
        }
        return first;
    }

    private Category check(Long userId, RecurringRuleRequest request, RecurringRule existing) {
        if (!currencyRepository.existsByCodeAndActiveTrue(request.currencyCode())) {
            throw ApiException.badRequest("INVALID_CURRENCY", "This currency is not supported.");
        }
        if (RecurringRule.AUTO_ADD.equals(request.mode()) && request.amount() == null) {
            throw ApiException.badRequest("AMOUNT_REQUIRED", "An automatic rule needs an amount.");
        }
        if (request.endDate() != null && request.endDate().isBefore(request.startDate())) {
            throw ApiException.badRequest("INVALID_END_DATE", "The end date cannot be before the start date.");
        }
        boolean sameCategory = existing != null && existing.getCategoryId().equals(request.categoryId())
                && existing.getType().equals(request.type());
        Category category = sameCategory
                ? categoryService.findByIds(userId, Set.of(request.categoryId())).get(request.categoryId())
                : categoryService.requireUsable(userId, request.categoryId(), request.type());
        if (category == null || category.isSystem()) {
            throw ApiException.badRequest("INVALID_CATEGORY", "Choose a valid category for this type.");
        }
        return category;
    }

    private static Integer monthlyDay(RecurringRuleRequest request) {
        return RecurrenceSchedule.MONTHLY.equals(request.frequency()) ? request.dayOfMonth() : null;
    }

    private static void apply(RecurringRule rule, RecurringRuleRequest request) {
        rule.setType(request.type());
        rule.setCategoryId(request.categoryId());
        rule.setCurrencyCode(request.currencyCode());
        rule.setAmount(request.amount());
        String description = request.description() == null ? null : request.description().trim();
        rule.setDescription(description == null || description.isEmpty() ? null : description);
        rule.setMode(request.mode());
        rule.setFrequency(request.frequency());
        rule.setIntervalCount(request.intervalCount().shortValue());
        Integer day = monthlyDay(request);
        rule.setDayOfMonth(day == null ? null : day.shortValue());
        rule.setStartDate(request.startDate());
        rule.setEndDate(request.endDate());
        rule.setRemindDaysBefore(request.remindDaysBefore().shortValue());
    }

    private RecurringRuleResponse respond(Long userId, RecurringRule rule) {
        return RecurringRuleResponse.from(rule, categoryService.findByIds(userId, Set.of(rule.getCategoryId())).get(rule.getCategoryId()));
    }

    private Map<Long, Category> categories(Long userId, List<RecurringRule> rules) {
        return categoryService.findByIds(userId, rules.stream().map(RecurringRule::getCategoryId).collect(Collectors.toSet()));
    }

    private RecurringRule load(Long userId, Long id) {
        return ruleRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ApiException.notFound("RECURRING_NOT_FOUND", "Recurring rule not found."));
    }

    private static LocalDate today() {
        return LocalDate.now(ZONE);
    }
}
