package com.moneymate.transaction.dto;

import java.math.BigDecimal;

public record GoalTotalRow(Long goalId, String type, BigDecimal total) {
}
