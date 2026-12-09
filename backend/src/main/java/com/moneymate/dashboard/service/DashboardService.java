package com.moneymate.dashboard.service;

import com.moneymate.category.entity.Category;
import com.moneymate.category.service.CategoryService;
import com.moneymate.common.exception.ApiException;
import com.moneymate.currency.entity.Currency;
import com.moneymate.currency.repository.CurrencyRepository;
import com.moneymate.currency.service.ExchangeRateService;
import com.moneymate.dashboard.dto.CategoryBreakdownItem;
import com.moneymate.dashboard.dto.SummaryResponse;
import com.moneymate.dashboard.dto.TagBreakdownItem;
import com.moneymate.dashboard.dto.TrendPoint;
import com.moneymate.transaction.dto.CategoryTotalRow;
import com.moneymate.tag.entity.Tag;
import com.moneymate.tag.service.TagService;
import com.moneymate.transaction.dto.MonthlyTotalRow;
import com.moneymate.transaction.dto.TagTotalRow;
import com.moneymate.transaction.dto.TotalRow;
import com.moneymate.transaction.dto.TransactionResponse;
import com.moneymate.transaction.service.TransactionService;
import com.moneymate.user.service.UserService;
import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Totals are summed per currency in the database, then converted to the base currency here at the latest rate
 * and rounded once at the end. Savings categories are left out of income/expense and shown as "saved".
 */
@Service
public class DashboardService {

    private final TransactionService transactionService;
    private final CategoryService categoryService;
    private final ExchangeRateService exchangeRateService;
    private final UserService userService;
    private final CurrencyRepository currencyRepository;
    private final TagService tagService;

    public DashboardService(TransactionService transactionService, CategoryService categoryService,
                            ExchangeRateService exchangeRateService, UserService userService,
                            CurrencyRepository currencyRepository, TagService tagService) {
        this.transactionService = transactionService;
        this.categoryService = categoryService;
        this.exchangeRateService = exchangeRateService;
        this.userService = userService;
        this.currencyRepository = currencyRepository;
        this.tagService = tagService;
    }

    @Transactional(readOnly = true)
    public SummaryResponse summary(Long userId, Integer month, Integer year) {
        YearMonth ym = resolve(month, year);
        String base = userService.getMe(userId).baseCurrency();
        List<Long> savingsIds = categoryService.systemCategoryIds(userId);
        LocalDate from = ym.atDay(1);
        LocalDate to = ym.atEndOfMonth();

        List<TotalRow> analysis = transactionService.totalsExcluding(userId, from, to, savingsIds);
        List<TotalRow> savings = transactionService.totalsOnly(userId, from, to, savingsIds);
        Map<String, BigDecimal> rates = rates(base, currencies(analysis, savings));

        BigDecimal income = BigDecimal.ZERO;
        BigDecimal expense = BigDecimal.ZERO;
        for (TotalRow row : analysis) {
            BigDecimal value = toBase(row.total(), row.currencyCode(), base, rates);
            if ("INCOME".equals(row.type())) income = income.add(value); else expense = expense.add(value);
        }
        // Money put into goals (Savings, an expense) minus money taken out (Savings Withdrawal, an income).
        BigDecimal saved = BigDecimal.ZERO;
        for (TotalRow row : savings) {
            BigDecimal value = toBase(row.total(), row.currencyCode(), base, rates);
            saved = "EXPENSE".equals(row.type()) ? saved.add(value) : saved.subtract(value);
        }

        BigDecimal balance = income.subtract(expense).subtract(saved);
        BigDecimal savingsRate = income.signum() == 0 ? null
                : income.subtract(expense).multiply(BigDecimal.valueOf(100)).divide(income, new MathContext(20));

        int places = decimals(base);
        return new SummaryResponse(ym.getMonthValue(), ym.getYear(), base, ExchangeRateService.round(income, places),
                ExchangeRateService.round(expense, places), ExchangeRateService.round(saved, places),
                ExchangeRateService.round(balance, places), savingsRate == null ? null : ExchangeRateService.round(savingsRate, 1));
    }

    /** Income vs expense for each of the last `months` months (including the current one), oldest first. */
    @Transactional(readOnly = true)
    public List<TrendPoint> trends(Long userId, int months) {
        int count = Math.min(Math.max(months, 1), 24);
        YearMonth last = YearMonth.now();
        return monthlyTrend(userId, last.minusMonths(count - 1L), last);
    }

    /** Income vs expense for every month from `first` to `last`, oldest first (months without data show zero). */
    @Transactional(readOnly = true)
    public List<TrendPoint> monthlyTrend(Long userId, YearMonth first, YearMonth last) {
        int count = (int) java.time.temporal.ChronoUnit.MONTHS.between(first, last) + 1;
        String base = userService.getMe(userId).baseCurrency();
        List<Long> savingsIds = categoryService.systemCategoryIds(userId);

        List<MonthlyTotalRow> rows = transactionService.monthlyTotals(userId, first.atDay(1), last.atEndOfMonth(), savingsIds);
        Map<String, BigDecimal> rates = rates(base, rows.stream().map(MonthlyTotalRow::currencyCode).toList());

        Map<YearMonth, BigDecimal[]> byMonth = new TreeMap<>();
        for (int i = 0; i < count; i++) {
            byMonth.put(first.plusMonths(i), new BigDecimal[] {BigDecimal.ZERO, BigDecimal.ZERO});
        }
        for (MonthlyTotalRow row : rows) {
            BigDecimal[] sums = byMonth.get(YearMonth.of(row.year(), row.month()));
            int index = "INCOME".equals(row.type()) ? 0 : 1;
            sums[index] = sums[index].add(toBase(row.total(), row.currencyCode(), base, rates));
        }
        int places = decimals(base);
        return byMonth.entrySet().stream()
                .map(e -> new TrendPoint(e.getKey().getYear(), e.getKey().getMonthValue(),
                        ExchangeRateService.round(e.getValue()[0], places), ExchangeRateService.round(e.getValue()[1], places)))
                .toList();
    }

    /** Expense per category for the month, biggest first, each with its share of the total. */
    @Transactional(readOnly = true)
    public List<CategoryBreakdownItem> categoryBreakdown(Long userId, Integer month, Integer year) {
        YearMonth ym = resolve(month, year);
        return breakdown(userId, "EXPENSE", ym.atDay(1), ym.atEndOfMonth());
    }

    /** Total per category (INCOME or EXPENSE) between two dates, biggest first. Savings categories are left out. */
    @Transactional(readOnly = true)
    public List<CategoryBreakdownItem> breakdown(Long userId, String type, LocalDate from, LocalDate to) {
        String base = userService.getMe(userId).baseCurrency();
        List<Long> savingsIds = categoryService.systemCategoryIds(userId);

        List<CategoryTotalRow> rows = transactionService.categoryTotals(userId, type, from, to, savingsIds);
        Map<String, BigDecimal> rates = rates(base, rows.stream().map(CategoryTotalRow::currencyCode).toList());

        Map<Long, BigDecimal> byCategory = new TreeMap<>();
        for (CategoryTotalRow row : rows) {
            byCategory.merge(row.categoryId(), toBase(row.total(), row.currencyCode(), base, rates), BigDecimal::add);
        }
        BigDecimal total = byCategory.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        Map<Long, Category> categories = categoryService.findByIds(userId, byCategory.keySet());
        int places = decimals(base);

        return byCategory.entrySet().stream()
                .sorted(Map.Entry.<Long, BigDecimal>comparingByValue().reversed())
                .map(e -> {
                    Category c = categories.get(e.getKey());
                    BigDecimal percent = total.signum() == 0 ? BigDecimal.ZERO
                            : e.getValue().multiply(BigDecimal.valueOf(100)).divide(total, new MathContext(20));
                    return new CategoryBreakdownItem(e.getKey(), c.getName(), c.getColor(),
                            ExchangeRateService.round(e.getValue(), places), ExchangeRateService.round(percent, 1));
                })
                .toList();
    }

    /** Expense per tag between two dates, biggest first. Savings categories are left out. */
    @Transactional(readOnly = true)
    public List<TagBreakdownItem> tagBreakdown(Long userId, LocalDate from, LocalDate to) {
        String base = userService.getMe(userId).baseCurrency();
        List<TagTotalRow> rows = transactionService.tagTotals(userId, from, to, categoryService.systemCategoryIds(userId));
        Map<String, BigDecimal> rates = rates(base, rows.stream().map(TagTotalRow::getCurrencyCode).toList());

        Map<Long, BigDecimal> byTag = new TreeMap<>();
        for (TagTotalRow row : rows) {
            byTag.merge(row.getTagId(), toBase(row.getTotal(), row.getCurrencyCode(), base, rates), BigDecimal::add);
        }
        Map<Long, Tag> tags = tagService.findByIds(userId, byTag.keySet());
        int places = decimals(base);
        return byTag.entrySet().stream()
                .sorted(Map.Entry.<Long, BigDecimal>comparingByValue().reversed())
                .map(e -> new TagBreakdownItem(e.getKey(), tags.get(e.getKey()).getName(), tags.get(e.getKey()).getColor(),
                        ExchangeRateService.round(e.getValue(), places)))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> recent(Long userId, int limit) {
        return transactionService.recent(userId, limit);
    }

    /** The user's base currency code, for reports that show it next to their figures. */
    @Transactional(readOnly = true)
    public String baseCurrency(Long userId) {
        return userService.getMe(userId).baseCurrency();
    }

    private YearMonth resolve(Integer month, Integer year) {
        if (month == null && year == null) {
            return YearMonth.now();
        }
        if (month == null || year == null || month < 1 || month > 12 || year < 2000 || year > 2100) {
            throw ApiException.badRequest("INVALID_PERIOD", "Give a valid month (1-12) and year.");
        }
        return YearMonth.of(year, month);
    }

    private Set<String> currencies(List<TotalRow> first, List<TotalRow> second) {
        Set<String> codes = new HashSet<>();
        first.forEach(r -> codes.add(r.currencyCode()));
        second.forEach(r -> codes.add(r.currencyCode()));
        return codes;
    }

    private Map<String, BigDecimal> rates(String base, Iterable<String> used) {
        Set<String> codes = new HashSet<>();
        used.forEach(codes::add);
        codes.add(base);
        return exchangeRateService.latestRates(codes);
    }

    private static BigDecimal toBase(BigDecimal amount, String from, String base, Map<String, BigDecimal> rates) {
        return from.equals(base) ? amount : ExchangeRateService.convert(amount, rates.get(from), rates.get(base));
    }

    private int decimals(String code) {
        return currencyRepository.findById(code).map(Currency::getDecimalPlaces).orElse((short) 2);
    }
}
