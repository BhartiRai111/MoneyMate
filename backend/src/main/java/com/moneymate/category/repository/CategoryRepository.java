package com.moneymate.category.repository;

import com.moneymate.category.entity.Category;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    Optional<Category> findByIdAndUserId(Long id, Long userId);

    List<Category> findByUserIdAndSystemTrue(Long userId);

    Optional<Category> findByUserIdAndSystemTrueAndType(Long userId, String type);

    List<Category> findByUserIdAndIdIn(Long userId, java.util.Collection<Long> ids);

    boolean existsByUserIdAndTypeAndNameIgnoreCase(Long userId, String type, String name);

    boolean existsByUserIdAndTypeAndNameIgnoreCaseAndIdNot(Long userId, String type, String name, Long id);

    @Query("""
            select c from Category c
            where c.userId = :userId
              and (:type is null or c.type = :type)
              and (:includeArchived = true or c.archived = false)
              and (:includeSystem = true or c.system = false)
            order by c.type, lower(c.name)
            """)
    List<Category> search(@Param("userId") Long userId, @Param("type") String type,
                          @Param("includeArchived") boolean includeArchived,
                          @Param("includeSystem") boolean includeSystem);

    /** True when any transaction, budget or recurring rule uses this category, so it must be archived, not deleted. */
    @Query(value = """
            select exists (select 1 from transactions where category_id = :id)
                or exists (select 1 from recurring_rules where category_id = :id)
                or exists (select 1 from budgets where category_id = :id)
            """, nativeQuery = true)
    boolean isInUse(@Param("id") Long id);
}
