package com.moneymate.goal.service;

import com.moneymate.category.entity.Category;
import com.moneymate.category.service.CategoryService;
import com.moneymate.common.exception.ApiException;
import com.moneymate.currency.entity.Currency;
import com.moneymate.currency.repository.CurrencyRepository;
import com.moneymate.currency.service.ExchangeRateService;
import com.moneymate.goal.dto.ContributionRequest;
import com.moneymate.goal.dto.GoalDetailResponse;
import com.moneymate.goal.dto.GoalRequest;
import com.moneymate.goal.dto.GoalResponse;
import com.moneymate.goal.entity.SavingsGoal;
import com.moneymate.goal.repository.SavingsGoalRepository;
import com.moneymate.notification.entity.Notification;
import com.moneymate.notification.service.NotificationService;
import com.moneymate.recurring.service.RecurringService;
import com.moneymate.transaction.dto.GoalTotalRow;
import com.moneymate.transaction.service.TransactionService;
import com.moneymate.user.service.UserService;
import java.math.BigDecimal;
import java.math.MathContext;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Money in a goal is a normal transaction linked to the goal: a deposit is an expense in the Savings category, a
 * withdrawal is an income in the Savings Withdrawal category. Both are in the base currency, and neither is part of
 * spending or budgets.
 */
@Service
public class GoalService {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final int TRANSACTIONS_SHOWN = 50;

    private final SavingsGoalRepository goalRepository;
    private final TransactionService transactionService;
    private final CategoryService categoryService;
    private final NotificationService notificationService;
    private final UserService userService;
    private final CurrencyRepository currencyRepository;

    public GoalService(SavingsGoalRepository goalRepository, TransactionService transactionService, CategoryService categoryService,
                       NotificationService notificationService, UserService userService, CurrencyRepository currencyRepository) {
        this.goalRepository = goalRepository;
        this.transactionService = transactionService;
        this.categoryService = categoryService;
        this.notificationService = notificationService;
        this.userService = userService;
        this.currencyRepository = currencyRepository;
    }

    @Transactional(readOnly = true)
    public List<GoalResponse> list(Long userId) {
        List<SavingsGoal> goals = goalRepository.findByUserIdOrderByCreatedAtDescIdDesc(userId);
        Map<Long, BigDecimal> saved = savedAmounts(userId, goals.stream().map(SavingsGoal::getId).toList());
        int places = decimals(userId);
        return goals.stream().map(g -> toResponse(g, saved.getOrDefault(g.getId(), BigDecimal.ZERO), places)).toList();
    }

    @Transactional(readOnly = true)
    public GoalDetailResponse get(Long userId, Long id) {
        SavingsGoal goal = load(userId, id);
        return new GoalDetailResponse(respond(userId, goal), transactionService.listForGoal(userId, id, TRANSACTIONS_SHOWN));
    }

    @Transactional
    public GoalResponse create(Long userId, GoalRequest request) {
        String name = request.name().trim();
        if (goalRepository.existsByUserIdAndNameIgnoreCase(userId, name)) {
            throw duplicate();
        }
        SavingsGoal goal = new SavingsGoal();
        goal.setUserId(userId);
        apply(goal, request, name);
        goalRepository.save(goal);
        return respond(userId, goal);
    }

    @Transactional
    public GoalResponse update(Long userId, Long id, GoalRequest request) {
        SavingsGoal goal = load(userId, id);
        String name = request.name().trim();
        if (goalRepository.existsByUserIdAndNameIgnoreCaseAndIdNot(userId, name, id)) {
            throw duplicate();
        }
        apply(goal, request, name);
        refreshStatus(goal, savedAmounts(userId, List.of(id)).getOrDefault(id, BigDecimal.ZERO));
        return respond(userId, goal);
    }

    @Transactional
    public GoalResponse deposit(Long userId, Long id, ContributionRequest request) {
        SavingsGoal goal = load(userId, id);
        if (SavingsGoal.ARCHIVED.equals(goal.getStatus())) {
            throw ApiException.badRequest("GOAL_ARCHIVED", "Restore this goal before adding money to it.");
        }
        move(userId, goal, Category.EXPENSE, request);
        return respond(userId, goal);
    }

    @Transactional
    public GoalResponse withdraw(Long userId, Long id, ContributionRequest request) {
        SavingsGoal goal = load(userId, id);
        BigDecimal saved = savedAmounts(userId, List.of(id)).getOrDefault(id, BigDecimal.ZERO);
        if (request.amount().compareTo(saved) > 0) {
            throw ApiException.badRequest("INSUFFICIENT_SAVINGS", "You cannot take out more than the " + saved.stripTrailingZeros().toPlainString() + " saved in this goal.");
        }
        move(userId, goal, Category.INCOME, request);
        return respond(userId, goal);
    }

    @Transactional
    public GoalResponse archive(Long userId, Long id) {
        SavingsGoal goal = load(userId, id);
        goal.setStatus(SavingsGoal.ARCHIVED);
        return respond(userId, goal);
    }

    /** Back to ACTIVE, or COMPLETED when the target has been reached. */
    @Transactional
    public GoalResponse restore(Long userId, Long id) {
        SavingsGoal goal = load(userId, id);
        goal.setStatus(SavingsGoal.ACTIVE);
        goal.setCompletedAt(null);
        refreshStatus(goal, savedAmounts(userId, List.of(id)).getOrDefault(id, BigDecimal.ZERO));
        return respond(userId, goal);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        SavingsGoal goal = load(userId, id);
        if (transactionService.countForGoal(userId, id) > 0) {
            throw ApiException.conflict("GOAL_HAS_TRANSACTIONS", "This goal has savings in it. Archive it instead of deleting.");
        }
        goalRepository.delete(goal);
    }

    // ---- helpers ----

    private void move(Long userId, SavingsGoal goal, String type, ContributionRequest request) {
        LocalDate today = LocalDate.now(RecurringService.ZONE);
        LocalDate date = request.transactionDate() != null ? request.transactionDate() : today;
        if (date.isAfter(today)) {
            throw ApiException.badRequest("INVALID_DATE", "The date cannot be in the future.");
        }
        String description = request.description() == null || request.description().isBlank() ? goal.getName() : request.description().trim();
        transactionService.createForGoal(userId, goal.getId(), type, categoryService.systemCategoryId(userId, type),
                userService.getMe(userId).baseCurrency(), request.amount(), date, description);
        refreshStatus(goal, savedAmounts(userId, List.of(goal.getId())).getOrDefault(goal.getId(), BigDecimal.ZERO));
    }

    /** Reaching the target completes the goal (with one notification); falling below it again re-opens the goal. */
    private void refreshStatus(SavingsGoal goal, BigDecimal saved) {
        if (SavingsGoal.ARCHIVED.equals(goal.getStatus())) {
            return;
        }
        boolean reached = saved.compareTo(goal.getTargetAmount()) >= 0;
        if (reached && SavingsGoal.ACTIVE.equals(goal.getStatus())) {
            goal.setStatus(SavingsGoal.COMPLETED);
            goal.setCompletedAt(Instant.now());
            notificationService.create(goal.getUserId(), Notification.GOAL_COMPLETED, "Goal reached: " + goal.getName(),
                    "You have saved the full " + goal.getTargetAmount().stripTrailingZeros().toPlainString() + " for " + goal.getName() + ".",
                    goal.getId());
        } else if (!reached && SavingsGoal.COMPLETED.equals(goal.getStatus())) {
            goal.setStatus(SavingsGoal.ACTIVE);
            goal.setCompletedAt(null);
        }
    }

    /** Deposits minus withdrawals for each goal. */
    private Map<Long, BigDecimal> savedAmounts(Long userId, Collection<Long> goalIds) {
        Map<Long, BigDecimal> saved = new HashMap<>();
        for (GoalTotalRow row : transactionService.goalTotals(userId, goalIds)) {
            BigDecimal signed = Category.EXPENSE.equals(row.type()) ? row.total() : row.total().negate();
            saved.merge(row.goalId(), signed, BigDecimal::add);
        }
        return saved;
    }

    private GoalResponse respond(Long userId, SavingsGoal goal) {
        BigDecimal saved = savedAmounts(userId, List.of(goal.getId())).getOrDefault(goal.getId(), BigDecimal.ZERO);
        return toResponse(goal, saved, decimals(userId));
    }

    private GoalResponse toResponse(SavingsGoal g, BigDecimal saved, int places) {
        BigDecimal percent = saved.multiply(HUNDRED).divide(g.getTargetAmount(), new MathContext(20));
        BigDecimal monthlyNeeded = null;
        LocalDate today = LocalDate.now(RecurringService.ZONE);
        if (g.getTargetDate() != null && g.getTargetDate().isAfter(today) && saved.compareTo(g.getTargetAmount()) < 0) {
            long months = ChronoUnit.MONTHS.between(today, g.getTargetDate());
            if (today.plusMonths(months).isBefore(g.getTargetDate())) {
                months++;
            }
            monthlyNeeded = ExchangeRateService.round(
                    g.getTargetAmount().subtract(saved).divide(BigDecimal.valueOf(Math.max(1, months)), new MathContext(20)), places);
        }
        return new GoalResponse(g.getId(), g.getName(), ExchangeRateService.round(g.getTargetAmount(), places), g.getTargetDate(),
                g.getIcon(), g.getColor(), g.getStatus(), g.getCompletedAt(), ExchangeRateService.round(saved, places),
                ExchangeRateService.round(percent, 1), monthlyNeeded);
    }

    private static void apply(SavingsGoal goal, GoalRequest request, String name) {
        goal.setName(name);
        goal.setTargetAmount(request.targetAmount());
        goal.setTargetDate(request.targetDate());
        goal.setIcon(request.icon());
        goal.setColor(request.color());
    }

    private int decimals(Long userId) {
        return currencyRepository.findById(userService.getMe(userId).baseCurrency()).map(Currency::getDecimalPlaces).orElse((short) 2);
    }

    private SavingsGoal load(Long userId, Long id) {
        return goalRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ApiException.notFound("GOAL_NOT_FOUND", "Savings goal not found."));
    }

    private static ApiException duplicate() {
        return ApiException.conflict("GOAL_EXISTS", "A goal with this name already exists.");
    }
}
