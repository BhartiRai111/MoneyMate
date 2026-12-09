package com.moneymate.dashboard.dto;

import java.math.BigDecimal;

public record CategoryBreakdownItem(Long categoryId, String name, String color, BigDecimal amount, BigDecimal percent) {
}
