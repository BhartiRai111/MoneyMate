package com.moneymate.transaction.dto;

import java.math.BigDecimal;

/** One aggregate line: a sum for a (type, currency) pair. Used by the dashboard and reports. */
public record TotalRow(String type, String currencyCode, BigDecimal total) {
}
