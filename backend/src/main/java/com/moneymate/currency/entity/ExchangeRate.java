package com.moneymate.currency.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

/** One fetched rate: how many INR one unit of the currency is worth. History is kept, newest wins. */
@Entity
@Table(name = "exchange_rates")
public class ExchangeRate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "currency_code", nullable = false, length = 3)
    private String currencyCode;

    @Column(name = "rate_to_inr", nullable = false, precision = 20, scale = 8)
    private BigDecimal rateToInr;

    @Column(nullable = false, length = 100)
    private String provider;

    @Column(name = "fetched_at", nullable = false)
    private Instant fetchedAt;

    public ExchangeRate() {
    }

    public ExchangeRate(String currencyCode, BigDecimal rateToInr, String provider, Instant fetchedAt) {
        this.currencyCode = currencyCode;
        this.rateToInr = rateToInr;
        this.provider = provider;
        this.fetchedAt = fetchedAt;
    }

    public Long getId() { return id; }
    public String getCurrencyCode() { return currencyCode; }
    public BigDecimal getRateToInr() { return rateToInr; }
    public String getProvider() { return provider; }
    public Instant getFetchedAt() { return fetchedAt; }
}
