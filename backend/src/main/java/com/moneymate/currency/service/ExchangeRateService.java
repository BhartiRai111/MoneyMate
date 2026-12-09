package com.moneymate.currency.service;

import com.moneymate.common.exception.ApiException;
import com.moneymate.config.AppProperties;
import com.moneymate.currency.entity.Currency;
import com.moneymate.currency.entity.ExchangeRate;
import com.moneymate.currency.repository.CurrencyRepository;
import com.moneymate.currency.repository.ExchangeRateRepository;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * Live-rate policy: rates are refreshed every few hours; a stored rate older than the freshness window is refreshed
 * on demand, and if that fails the caller gets a 503 instead of an invented number.
 */
@Service
public class ExchangeRateService {

    private static final Logger log = LoggerFactory.getLogger(ExchangeRateService.class);
    public static final String BASE = "INR";
    private static final MathContext PRECISION = new MathContext(20);

    private final ExchangeRateRepository exchangeRateRepository;
    private final CurrencyRepository currencyRepository;
    private final ExchangeRateClient client;
    private final AppProperties properties;

    public ExchangeRateService(ExchangeRateRepository exchangeRateRepository, CurrencyRepository currencyRepository,
                               ExchangeRateClient client, AppProperties properties) {
        this.exchangeRateRepository = exchangeRateRepository;
        this.currencyRepository = currencyRepository;
        this.client = client;
        this.properties = properties;
    }

    @Scheduled(initialDelay = 5_000, fixedRateString = "${app.rates.refresh-interval}")
    public void scheduledRefresh() {
        try {
            refresh();
        } catch (Exception e) {
            log.warn("Scheduled exchange-rate refresh failed: {}", e.getMessage());
        }
    }

    /** Fetches rates from the provider and stores one new row per active currency. */
    public void refresh() {
        Map<String, BigDecimal> fetched = client.fetchRatesToInr();
        Instant now = Instant.now();
        List<ExchangeRate> rows = new ArrayList<>();
        for (Currency currency : currencyRepository.findByActiveTrueOrderByCodeAsc()) {
            BigDecimal rate = fetched.get(currency.getCode());
            if (rate != null && !BASE.equals(currency.getCode())) {
                rows.add(new ExchangeRate(currency.getCode(), rate, ExchangeRateClient.PROVIDER, now));
            }
        }
        exchangeRateRepository.saveAll(rows);
        log.info("Stored {} exchange rates", rows.size());
    }

    /** Latest fresh rate_to_inr for each requested currency (INR is always 1). */
    public Map<String, BigDecimal> latestRates(Collection<String> codes) {
        Set<String> needed = new HashSet<>(codes);
        needed.remove(BASE);
        Map<String, BigDecimal> rates = new HashMap<>();
        rates.put(BASE, BigDecimal.ONE);
        if (needed.isEmpty()) {
            return rates;
        }
        List<ExchangeRate> stored = fresh(needed);
        if (stored.size() < needed.size()) {
            try {
                refresh();
                stored = fresh(needed);
            } catch (Exception e) {
                log.warn("On-demand exchange-rate refresh failed: {}", e.getMessage());
            }
        }
        stored.forEach(r -> rates.put(r.getCurrencyCode(), r.getRateToInr()));
        if (!rates.keySet().containsAll(needed)) {
            throw ApiException.serviceUnavailable("RATE_UNAVAILABLE", "Exchange rates are not available right now. Please try again later.");
        }
        return rates;
    }

    /** All stored rates that are still inside the freshness window. */
    public List<ExchangeRate> latestFresh() {
        return fresh(currencyRepository.findByActiveTrueOrderByCodeAsc().stream()
                .map(Currency::getCode).filter(c -> !BASE.equals(c)).toList());
    }

    /** amount × rate_to_inr(from) ÷ rate_to_inr(to), at full precision. Round only the final figure. */
    public static BigDecimal convert(BigDecimal amount, BigDecimal fromRateToInr, BigDecimal toRateToInr) {
        return amount.multiply(fromRateToInr).divide(toRateToInr, PRECISION);
    }

    /** Rounds to the currency's own number of decimals (HALF_EVEN). */
    public static BigDecimal round(BigDecimal value, int decimalPlaces) {
        return value.setScale(decimalPlaces, RoundingMode.HALF_EVEN);
    }

    private List<ExchangeRate> fresh(Collection<String> codes) {
        Instant oldest = Instant.now().minus(properties.rates().freshness());
        return exchangeRateRepository.findLatest(codes).stream().filter(r -> r.getFetchedAt().isAfter(oldest)).toList();
    }
}
