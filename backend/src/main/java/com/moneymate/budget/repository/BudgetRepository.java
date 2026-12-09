package com.moneymate.budget.repository;

import com.moneymate.budget.entity.Budget;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BudgetRepository extends JpaRepository<Budget, Long> {

    Optional<Budget> findByIdAndUserId(Long id, Long userId);

    List<Budget> findByUserIdAndMonthAndYear(Long userId, short month, short year);

    boolean existsByUserIdAndCategoryIdAndMonthAndYear(Long userId, Long categoryId, short month, short year);

    boolean existsByUserIdAndCategoryIdIsNullAndMonthAndYear(Long userId, short month, short year);
}
