package com.moneymate.currency.dto;

import com.moneymate.currency.entity.ExchangeRate;
import java.math.BigDecimal;
import java.time.Instant;

public record RateResponse(String currencyCode, BigDecimal rateToInr, Instant fetchedAt) {

    public static RateResponse from(ExchangeRate r) {
        return new RateResponse(r.getCurrencyCode(), r.getRateToInr(), r.getFetchedAt());
    }
}
