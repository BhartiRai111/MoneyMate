package com.moneymate.budget.service;

import com.moneymate.budget.dto.BudgetRequest;
import com.moneymate.budget.dto.BudgetResponse;
import com.moneymate.budget.entity.Budget;
import com.moneymate.budget.repository.BudgetRepository;
import com.moneymate.category.entity.Category;
import com.moneymate.category.service.CategoryService;
import com.moneymate.common.exception.ApiException;
import com.moneymate.currency.entity.Currency;
import com.moneymate.currency.repository.CurrencyRepository;
import com.moneymate.currency.service.ExchangeRateService;
import com.moneymate.notification.entity.Notification;
import com.moneymate.notification.service.NotificationService;
import com.moneymate.transaction.dto.CategoryTotalRow;
import com.moneymate.transaction.dto.TotalRow;
import com.moneymate.transaction.service.TransactionService;
import com.moneymate.user.service.UserService;
import java.math.BigDecimal;
import java.math.MathContext;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Spending is counted in the base currency at current rates; Savings categories never count against a budget. */
@Service
public class BudgetService {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal WARNING_AT = BigDecimal.valueOf(80);

    /** Spending of one month: the overall total and the total per category, in base currency, full precision. */
    private record Spending(BigDecimal overall, Map<Long, BigDecimal> byCategory) {}

    private final BudgetRepository budgetRepository;
    private final CategoryService categoryService;
    private final TransactionService transactionService;
    private final ExchangeRateService exchangeRateService;
    private final NotificationService notificationService;
    private final UserService userService;
    private final CurrencyRepository currencyRepository;

    public BudgetService(BudgetRepository budgetRepository, CategoryService categoryService, TransactionService transactionService,
                         ExchangeRateService exchangeRateService, NotificationService notificationService,
                         UserService userService, CurrencyRepository currencyRepository) {
        this.budgetRepository = budgetRepository;
        this.categoryService = categoryService;
        this.transactionService = transactionService;
        this.exchangeRateService = exchangeRateService;
        this.notificationService = notificationService;
        this.userService = userService;
        this.currencyRepository = currencyRepository;
    }

    @Transactional(readOnly = true)
    public List<BudgetResponse> list(Long userId, Integer month, Integer year) {
        YearMonth ym = resolve(month, year);
        List<Budget> budgets = budgetRepository.findByUserIdAndMonthAndYear(userId, (short) ym.getMonthValue(), (short) ym.getYear());
        if (budgets.isEmpty()) {
            return List.of();
        }
        String base = userService.getMe(userId).baseCurrency();
        Spending spending = spending(userId, ym, base);
        Map<Long, Category> categories = categoryService.findByIds(userId,
                budgets.stream().map(Budget::getCategoryId).filter(java.util.Objects::nonNull).collect(java.util.stream.Collectors.toSet()));
        int places = decimals(base);

        // Overall budget first, then the category budgets by name.
        return budgets.stream()
                .map(b -> toResponse(b, categories.get(b.getCategoryId()), spending, places))
                .sorted(Comparator.comparing((BudgetResponse r) -> r.categoryId() != null)
                        .thenComparing(r -> r.categoryName() == null ? "" : r.categoryName().toLowerCase()))
                .toList();
    }

    @Transactional
    public BudgetResponse create(Long userId, BudgetRequest request) {
        YearMonth ym = resolve(request.month(), request.year());
        short month = (short) ym.getMonthValue();
        short year = (short) ym.getYear();

        Category category = null;
        if (request.categoryId() != null) {
            category = categoryService.requireUsable(userId, request.categoryId(), Category.EXPENSE);
            if (category.isSystem()) {
                throw ApiException.badRequest("SYSTEM_CATEGORY", "Savings categories cannot have a budget.");
            }
        }
        boolean exists = request.categoryId() == null
                ? budgetRepository.existsByUserIdAndCategoryIdIsNullAndMonthAndYear(userId, month, year)
                : budgetRepository.existsByUserIdAndCategoryIdAndMonthAndYear(userId, request.categoryId(), month, year);
        if (exists) {
            throw ApiException.conflict("BUDGET_EXISTS", "A budget for this category and month already exists.");
        }

        Budget budget = new Budget();
        budget.setUserId(userId);
        budget.setCategoryId(request.categoryId());
        budget.setCategoryType(category == null ? null : Category.EXPENSE);
        budget.setAmount(request.amount());
        budget.setMonth(month);
        budget.setYear(year);
        budgetRepository.save(budget);
        return single(userId, budget, category);
    }

    /** Only the amount can change; for another category or month, create a new budget. */
    @Transactional
    public BudgetResponse updateAmount(Long userId, Long id, BudgetRequest request) {
        Budget budget = load(userId, id);
        budget.setAmount(request.amount());
        Category category = budget.getCategoryId() == null ? null
                : categoryService.findByIds(userId, Set.of(budget.getCategoryId())).get(budget.getCategoryId());
        return single(userId, budget, category);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        budgetRepository.delete(load(userId, id));
    }

    /**
     * Called after an expense is saved. Creates one notification when a budget passes 80% and one when it passes 100%
     * (never twice for the same budget, because the budget id is the notification reference).
     */
    @Transactional
    public void checkAlerts(Long userId, YearMonth ym) {
        List<Budget> budgets = budgetRepository.findByUserIdAndMonthAndYear(userId, (short) ym.getMonthValue(), (short) ym.getYear());
        if (budgets.isEmpty()) {
            return;
        }
        String base = userService.getMe(userId).baseCurrency();
        Spending spending = spending(userId, ym, base);
        Map<Long, Category> categories = categoryService.findByIds(userId,
                budgets.stream().map(Budget::getCategoryId).filter(java.util.Objects::nonNull).collect(java.util.stream.Collectors.toSet()));
        int places = decimals(base);

        for (Budget b : budgets) {
            BigDecimal spent = spentFor(b, spending);
            BigDecimal percent = spent.multiply(HUNDRED).divide(b.getAmount(), new MathContext(20));
            String type = percent.compareTo(HUNDRED) >= 0 ? Notification.BUDGET_EXCEEDED
                    : percent.compareTo(WARNING_AT) >= 0 ? Notification.BUDGET_WARNING : null;
            if (type == null || notificationService.alreadySent(userId, type, b.getId())) {
                continue;
            }
            Category category = categories.get(b.getCategoryId());
            String name = category == null ? "Overall" : category.getName();
            boolean exceeded = Notification.BUDGET_EXCEEDED.equals(type);
            notificationService.create(userId, type,
                    exceeded ? name + " budget exceeded" : name + " budget at " + ExchangeRateService.round(percent, 0) + "%",
                    "You have spent " + base + " " + ExchangeRateService.round(spent, places) + " of your " + base + " "
                            + ExchangeRateService.round(b.getAmount(), places) + " " + name + " budget for " + ym.getMonthValue() + "/" + ym.getYear() + ".",
                    b.getId());
        }
    }

    private BudgetResponse single(Long userId, Budget budget, Category category) {
        YearMonth ym = YearMonth.of(budget.getYear(), budget.getMonth());
        String base = userService.getMe(userId).baseCurrency();
        return toResponse(budget, category, spending(userId, ym, base), decimals(base));
    }

    private BudgetResponse toResponse(Budget b, Category category, Spending spending, int places) {
        BigDecimal spent = spentFor(b, spending);
        BigDecimal percent = spent.multiply(HUNDRED).divide(b.getAmount(), new MathContext(20));
        return new BudgetResponse(b.getId(), b.getCategoryId(), category == null ? null : category.getName(),
                ExchangeRateService.round(b.getAmount(), places), b.getMonth(), b.getYear(),
                ExchangeRateService.round(spent, places), ExchangeRateService.round(b.getAmount().subtract(spent), places),
                ExchangeRateService.round(percent, 1));
    }

    private static BigDecimal spentFor(Budget b, Spending spending) {
        return b.getCategoryId() == null ? spending.overall() : spending.byCategory().getOrDefault(b.getCategoryId(), BigDecimal.ZERO);
    }

    private Spending spending(Long userId, YearMonth ym, String base) {
        List<Long> savingsIds = categoryService.systemCategoryIds(userId);
        List<TotalRow> totals = transactionService.totalsExcluding(userId, ym.atDay(1), ym.atEndOfMonth(), savingsIds);
        List<CategoryTotalRow> perCategory = transactionService.categoryTotals(userId, Category.EXPENSE, ym.atDay(1), ym.atEndOfMonth(), savingsIds);

        Set<String> codes = new HashSet<>();
        totals.forEach(r -> codes.add(r.currencyCode()));
        perCategory.forEach(r -> codes.add(r.currencyCode()));
        codes.add(base);
        Map<String, BigDecimal> rates = exchangeRateService.latestRates(codes);

        BigDecimal overall = BigDecimal.ZERO;
        for (TotalRow row : totals) {
            if (Category.EXPENSE.equals(row.type())) {
                overall = overall.add(toBase(row.total(), row.currencyCode(), base, rates));
            }
        }
        Map<Long, BigDecimal> byCategory = new HashMap<>();
        for (CategoryTotalRow row : perCategory) {
            byCategory.merge(row.categoryId(), toBase(row.total(), row.currencyCode(), base, rates), BigDecimal::add);
        }
        return new Spending(overall, byCategory);
    }

    private static BigDecimal toBase(BigDecimal amount, String from, String base, Map<String, BigDecimal> rates) {
        return from.equals(base) ? amount : ExchangeRateService.convert(amount, rates.get(from), rates.get(base));
    }

    private YearMonth resolve(Integer month, Integer year) {
        if (month == null && year == null) {
            return YearMonth.now();
        }
        if (month == null || year == null) {
            throw ApiException.badRequest("INVALID_PERIOD", "Give both month and year.");
        }
        return YearMonth.of(year, month);
    }

    private int decimals(String code) {
        return currencyRepository.findById(code).map(Currency::getDecimalPlaces).orElse((short) 2);
    }

    private Budget load(Long userId, Long id) {
        return budgetRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ApiException.notFound("BUDGET_NOT_FOUND", "Budget not found."));
    }
}
