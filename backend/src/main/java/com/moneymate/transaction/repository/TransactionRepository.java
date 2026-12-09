package com.moneymate.transaction.repository;

import com.moneymate.transaction.dto.CategoryTotalRow;
import com.moneymate.transaction.dto.GoalTotalRow;
import com.moneymate.transaction.dto.MonthlyTotalRow;
import com.moneymate.transaction.dto.TagTotalRow;
import com.moneymate.transaction.dto.TotalRow;
import com.moneymate.transaction.entity.Transaction;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransactionRepository extends JpaRepository<Transaction, Long>, JpaSpecificationExecutor<Transaction> {

    Optional<Transaction> findByIdAndUserId(Long id, Long userId);

    boolean existsByRecurringRuleIdAndTransactionDate(Long recurringRuleId, LocalDate transactionDate);

    long countByUserIdAndGoalId(Long userId, Long goalId);

    List<Transaction> findByUserIdAndGoalIdOrderByTransactionDateDescIdDesc(Long userId, Long goalId, Pageable pageable);

    /** Money put into (EXPENSE) and taken out of (INCOME) each goal. */
    @Query("""
            select new com.moneymate.transaction.dto.GoalTotalRow(t.goalId, t.type, sum(t.amount))
            from Transaction t
            where t.userId = :userId and t.goalId in :goalIds
            group by t.goalId, t.type
            """)
    List<GoalTotalRow> goalTotals(@Param("userId") Long userId, @Param("goalIds") Collection<Long> goalIds);

    /** Expense per tag and currency. A transaction with two tags counts once for each of them. */
    @Query(value = """
            select l.tag_id as tagId, t.currency_code as currencyCode, sum(t.amount) as total
            from transactions t join transaction_tags l on l.transaction_id = t.id
            where t.user_id = :userId and t.type = 'EXPENSE' and t.transaction_date between :from and :to
              and t.category_id not in (:categoryIds)
            group by l.tag_id, t.currency_code
            """, nativeQuery = true)
    List<TagTotalRow> tagTotals(@Param("userId") Long userId, @Param("from") LocalDate from, @Param("to") LocalDate to,
                                @Param("categoryIds") Collection<Long> categoryIds);

    List<Transaction> findByUserIdAndTransactionDateBetweenOrderByTransactionDateAscIdAsc(Long userId, LocalDate from, LocalDate to);

    List<Transaction> findByUserIdOrderByTransactionDateDescIdDesc(Long userId, Pageable pageable);

    /** Income and expense totals per currency. `categoryIds` are the categories to leave out (or only include, see below). */
    @Query("""
            select new com.moneymate.transaction.dto.TotalRow(t.type, t.currencyCode, sum(t.amount))
            from Transaction t
            where t.userId = :userId and t.transactionDate between :from and :to
              and t.categoryId not in :categoryIds
            group by t.type, t.currencyCode
            """)
    List<TotalRow> totalsExcluding(@Param("userId") Long userId, @Param("from") LocalDate from, @Param("to") LocalDate to,
                                   @Param("categoryIds") Collection<Long> categoryIds);

    /** Same totals, but only for the given categories (used for the savings categories). */
    @Query("""
            select new com.moneymate.transaction.dto.TotalRow(t.type, t.currencyCode, sum(t.amount))
            from Transaction t
            where t.userId = :userId and t.transactionDate between :from and :to
              and t.categoryId in :categoryIds
            group by t.type, t.currencyCode
            """)
    List<TotalRow> totalsOnly(@Param("userId") Long userId, @Param("from") LocalDate from, @Param("to") LocalDate to,
                              @Param("categoryIds") Collection<Long> categoryIds);

    @Query("""
            select new com.moneymate.transaction.dto.CategoryTotalRow(t.categoryId, t.currencyCode, sum(t.amount))
            from Transaction t
            where t.userId = :userId and t.type = :type and t.transactionDate between :from and :to
              and t.categoryId not in :categoryIds
            group by t.categoryId, t.currencyCode
            """)
    List<CategoryTotalRow> categoryTotals(@Param("userId") Long userId, @Param("type") String type,
                                          @Param("from") LocalDate from, @Param("to") LocalDate to,
                                          @Param("categoryIds") Collection<Long> categoryIds);

    @Query("""
            select new com.moneymate.transaction.dto.MonthlyTotalRow(year(t.transactionDate), month(t.transactionDate),
                                                                     t.type, t.currencyCode, sum(t.amount))
            from Transaction t
            where t.userId = :userId and t.transactionDate between :from and :to
              and t.categoryId not in :categoryIds
            group by year(t.transactionDate), month(t.transactionDate), t.type, t.currencyCode
            """)
    List<MonthlyTotalRow> monthlyTotals(@Param("userId") Long userId, @Param("from") LocalDate from, @Param("to") LocalDate to,
                                        @Param("categoryIds") Collection<Long> categoryIds);
}
