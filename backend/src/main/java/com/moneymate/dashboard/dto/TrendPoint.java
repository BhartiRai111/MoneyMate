package com.moneymate.dashboard.dto;

import java.math.BigDecimal;

public record TrendPoint(int year, int month, BigDecimal income, BigDecimal expense) {
}
