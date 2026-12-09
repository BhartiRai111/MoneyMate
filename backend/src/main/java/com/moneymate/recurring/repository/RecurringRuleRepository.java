package com.moneymate.recurring.repository;

import com.moneymate.recurring.entity.RecurringRule;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecurringRuleRepository extends JpaRepository<RecurringRule, Long> {

    Optional<RecurringRule> findByIdAndUserId(Long id, Long userId);

    List<RecurringRule> findByUserIdOrderByNextRunDateAscIdAsc(Long userId);

    List<RecurringRule> findByUserIdAndActiveTrue(Long userId);

    /** Rules the daily job has to look at: active, of one mode, next date on or before the given day. */
    List<RecurringRule> findByActiveTrueAndModeAndNextRunDateLessThanEqual(String mode, LocalDate date);
}
