package com.moneymate.auth.repository;

import com.moneymate.auth.entity.EmailVerification;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmailVerificationRepository extends JpaRepository<EmailVerification, Long> {

    Optional<EmailVerification> findFirstByUserIdAndPurposeOrderByCreatedAtDesc(Long userId, String purpose);

    Optional<EmailVerification> findFirstByUserIdAndPurposeAndUsedAtIsNullAndInvalidatedAtIsNullOrderByCreatedAtDesc(
            Long userId, String purpose);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update EmailVerification e set e.invalidatedAt = :now "
            + "where e.userId = :userId and e.purpose = :purpose and e.usedAt is null and e.invalidatedAt is null")
    int invalidateActive(@Param("userId") Long userId, @Param("purpose") String purpose, @Param("now") Instant now);
}
