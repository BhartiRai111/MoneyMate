package com.moneymate.currency.repository;

import com.moneymate.currency.entity.ExchangeRate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ExchangeRateRepository extends JpaRepository<ExchangeRate, Long> {

    /** The newest stored rate of each requested currency. */
    @Query("""
            select e from ExchangeRate e
            where e.currencyCode in :codes
              and e.fetchedAt = (select max(e2.fetchedAt) from ExchangeRate e2 where e2.currencyCode = e.currencyCode)
            """)
    List<ExchangeRate> findLatest(@Param("codes") Collection<String> codes);
}
