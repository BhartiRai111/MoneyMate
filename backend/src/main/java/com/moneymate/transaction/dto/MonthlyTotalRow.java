package com.moneymate.transaction.dto;

import java.math.BigDecimal;

public record MonthlyTotalRow(int year, int month, String type, String currencyCode, BigDecimal total) {
}
