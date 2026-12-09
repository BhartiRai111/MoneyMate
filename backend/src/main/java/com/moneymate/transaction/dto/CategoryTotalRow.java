package com.moneymate.transaction.dto;

import java.math.BigDecimal;

public record CategoryTotalRow(Long categoryId, String currencyCode, BigDecimal total) {
}
