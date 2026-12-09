package com.moneymate.transaction.service;

import com.moneymate.category.entity.Category;
import com.moneymate.category.service.CategoryService;
import com.moneymate.common.exception.ApiException;
import com.moneymate.common.response.PageResponse;
import com.moneymate.currency.repository.CurrencyRepository;
import com.moneymate.transaction.dto.CategoryTotalRow;
import com.moneymate.transaction.dto.MonthlyTotalRow;
import com.moneymate.transaction.dto.TotalRow;
import com.moneymate.transaction.dto.TransactionRequest;
import com.moneymate.transaction.dto.TransactionResponse;
import com.moneymate.transaction.entity.Transaction;
import com.moneymate.transaction.event.ExpenseChangedEvent;
import com.moneymate.transaction.repository.TransactionRepository;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransactionService {

    private static final Set<String> SORT_FIELDS = Set.of("transactionDate", "amount");
    private static final int MAX_PAGE_SIZE = 100;

    private final TransactionRepository transactionRepository;
    private final CategoryService categoryService;
    private final CurrencyRepository currencyRepository;
    private final ApplicationEventPublisher eventPublisher;

    public TransactionService(TransactionRepository transactionRepository, CategoryService categoryService,
                              CurrencyRepository currencyRepository, ApplicationEventPublisher eventPublisher) {
        this.transactionRepository = transactionRepository;
        this.categoryService = categoryService;
        this.currencyRepository = currencyRepository;
        this.eventPublisher = eventPublisher;
    }

    /** Every filter is optional. The user id filter is always applied, so nobody can read another user's data. */
    @Transactional(readOnly = true)
    public PageResponse<TransactionResponse> list(Long userId, String type, Long categoryId, String currency,
                                                  LocalDate from, LocalDate to, String search,
                                                  int page, int size, String sortField, String sortDirection) {
        Specification<Transaction> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            p.add(cb.equal(root.get("userId"), userId));
            if (type != null && !type.isBlank()) p.add(cb.equal(root.get("type"), type));
            if (categoryId != null) p.add(cb.equal(root.get("categoryId"), categoryId));
            if (currency != null && !currency.isBlank()) p.add(cb.equal(root.get("currencyCode"), currency));
            if (from != null) p.add(cb.greaterThanOrEqualTo(root.get("transactionDate"), from));
            if (to != null) p.add(cb.lessThanOrEqualTo(root.get("transactionDate"), to));
            if (search != null && !search.isBlank()) {
                p.add(cb.like(cb.lower(root.get("description")), "%" + search.trim().toLowerCase(Locale.ROOT) + "%"));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };

        String field = SORT_FIELDS.contains(sortField) ? sortField : "transactionDate";
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDirection) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Sort sort = Sort.by(direction, field).and(Sort.by(Sort.Direction.DESC, "id"));
        Page<Transaction> result = transactionRepository.findAll(spec,
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE), sort));

        Map<Long, Category> categories = categoryService.findByIds(userId,
                result.getContent().stream().map(Transaction::getCategoryId).collect(java.util.stream.Collectors.toSet()));
        return PageResponse.from(result, t -> TransactionResponse.from(t, categories.get(t.getCategoryId())));
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> recent(Long userId, int limit) {
        List<Transaction> items = transactionRepository.findByUserIdOrderByTransactionDateDescIdDesc(
                userId, PageRequest.of(0, Math.min(Math.max(limit, 1), 50)));
        Map<Long, Category> categories = categoryService.findByIds(userId,
                items.stream().map(Transaction::getCategoryId).collect(java.util.stream.Collectors.toSet()));
        return items.stream().map(t -> TransactionResponse.from(t, categories.get(t.getCategoryId()))).toList();
    }

    /** Every transaction between two dates, oldest first, for the CSV export. */
    @Transactional(readOnly = true)
    public List<TransactionResponse> listForExport(Long userId, LocalDate from, LocalDate to) {
        List<Transaction> items = transactionRepository.findByUserIdAndTransactionDateBetweenOrderByTransactionDateAscIdAsc(userId, from, to);
        Map<Long, Category> categories = categoryService.findByIds(userId,
                items.stream().map(Transaction::getCategoryId).collect(java.util.stream.Collectors.toSet()));
        return items.stream().map(t -> TransactionResponse.from(t, categories.get(t.getCategoryId()))).toList();
    }

    // ---- totals for the dashboard / reports. Savings categories are passed in `excluded` and kept out of the analysis.

    @Transactional(readOnly = true)
    public List<TotalRow> totalsExcluding(Long userId, LocalDate from, LocalDate to, List<Long> excluded) {
        return transactionRepository.totalsExcluding(userId, from, to, excluded);
    }

    @Transactional(readOnly = true)
    public List<TotalRow> totalsOnly(Long userId, LocalDate from, LocalDate to, List<Long> included) {
        return transactionRepository.totalsOnly(userId, from, to, included);
    }

    @Transactional(readOnly = true)
    public List<CategoryTotalRow> categoryTotals(Long userId, String type, LocalDate from, LocalDate to, List<Long> excluded) {
        return transactionRepository.categoryTotals(userId, type, from, to, excluded);
    }

    @Transactional(readOnly = true)
    public List<MonthlyTotalRow> monthlyTotals(Long userId, LocalDate from, LocalDate to, List<Long> excluded) {
        return transactionRepository.monthlyTotals(userId, from, to, excluded);
    }

    @Transactional(readOnly = true)
    public TransactionResponse get(Long userId, Long id) {
        Transaction t = load(userId, id);
        return TransactionResponse.from(t, categoryService.findByIds(userId, Set.of(t.getCategoryId())).get(t.getCategoryId()));
    }

    @Transactional
    public TransactionResponse create(Long userId, TransactionRequest request) {
        Category category = checkRequest(userId, request, null);
        Transaction t = new Transaction();
        t.setUserId(userId);
        apply(t, request);
        Transaction saved = transactionRepository.save(t);
        announceExpense(saved);
        return TransactionResponse.from(saved, category);
    }

    @Transactional
    public TransactionResponse update(Long userId, Long id, TransactionRequest request) {
        Transaction t = load(userId, id);
        Category category = checkRequest(userId, request, t);
        apply(t, request);
        announceExpense(t);
        return TransactionResponse.from(t, category);
    }

    /**
     * Used by the recurring-rule job and the "pay bill" action. The rule has already checked the category and currency.
     * Returns false (and adds nothing) when this rule already has a transaction on that date, so re-runs are safe.
     */
    @Transactional
    public boolean createFromRule(Long userId, Long ruleId, String type, Long categoryId, String currencyCode,
                                  java.math.BigDecimal amount, LocalDate date, String description) {
        if (transactionRepository.existsByRecurringRuleIdAndTransactionDate(ruleId, date)) {
            return false;
        }
        Transaction t = new Transaction();
        t.setUserId(userId);
        t.setType(type);
        t.setCategoryId(categoryId);
        t.setCurrencyCode(currencyCode);
        t.setAmount(amount);
        t.setTransactionDate(date);
        t.setDescription(description);
        t.setSource(Transaction.RECURRING);
        t.setRecurringRuleId(ruleId);
        announceExpense(transactionRepository.save(t));
        return true;
    }

    @Transactional
    public void delete(Long userId, Long id) {
        transactionRepository.delete(load(userId, id));
    }

    /**
     * The category must belong to the user and match the type. A transaction that keeps its own (possibly archived)
     * category can still be edited. Savings categories are only for goals, so they are refused here.
     */
    private Category checkRequest(Long userId, TransactionRequest request, Transaction existing) {
        if (!currencyRepository.existsByCodeAndActiveTrue(request.currencyCode())) {
            throw ApiException.badRequest("INVALID_CURRENCY", "This currency is not supported.");
        }
        boolean sameCategory = existing != null && existing.getCategoryId().equals(request.categoryId())
                && existing.getType().equals(request.type());
        Category category = sameCategory
                ? categoryService.findByIds(userId, Set.of(request.categoryId())).get(request.categoryId())
                : categoryService.requireUsable(userId, request.categoryId(), request.type());
        if (category == null) {
            throw ApiException.badRequest("INVALID_CATEGORY", "Choose a valid category for this type.");
        }
        if (category.isSystem()) {
            throw ApiException.badRequest("SYSTEM_CATEGORY", "Savings categories can only be used through savings goals.");
        }
        return category;
    }

    private void announceExpense(Transaction t) {
        if ("EXPENSE".equals(t.getType())) {
            eventPublisher.publishEvent(new ExpenseChangedEvent(t.getUserId(), t.getTransactionDate()));
        }
    }

    private static void apply(Transaction t, TransactionRequest request) {
        t.setType(request.type());
        t.setCategoryId(request.categoryId());
        t.setCurrencyCode(request.currencyCode());
        t.setAmount(request.amount());
        t.setTransactionDate(request.transactionDate());
        String description = request.description() == null ? null : request.description().trim();
        t.setDescription(description == null || description.isEmpty() ? null : description);
    }

    private Transaction load(Long userId, Long id) {
        return transactionRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ApiException.notFound("TRANSACTION_NOT_FOUND", "Transaction not found."));
    }
}
