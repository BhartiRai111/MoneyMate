package com.moneymate.dashboard.dto;

import java.math.BigDecimal;

/** All amounts are in the user's base currency, at current rates. savingsRate is a percentage, null when there is no income. */
public record SummaryResponse(int month, int year, String baseCurrency, BigDecimal income, BigDecimal expense,
                              BigDecimal saved, BigDecimal balance, BigDecimal savingsRate) {
}
