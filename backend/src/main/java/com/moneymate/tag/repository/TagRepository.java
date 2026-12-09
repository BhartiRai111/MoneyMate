package com.moneymate.tag.repository;

import com.moneymate.tag.entity.Tag;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TagRepository extends JpaRepository<Tag, Long> {

    Optional<Tag> findByIdAndUserId(Long id, Long userId);

    List<Tag> findByUserIdOrderByNameAsc(Long userId);

    List<Tag> findByUserIdAndIdIn(Long userId, Collection<Long> ids);

    boolean existsByUserIdAndNameIgnoreCase(Long userId, String name);

    boolean existsByUserIdAndNameIgnoreCaseAndIdNot(Long userId, String name, Long id);
}
