package com.moneymate.transaction.repository;

import com.moneymate.transaction.dto.CategoryTotalRow;
import com.moneymate.transaction.dto.MonthlyTotalRow;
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
