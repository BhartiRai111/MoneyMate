package com.moneymate.goal.dto;

import com.moneymate.transaction.dto.TransactionResponse;
import java.util.List;

public record GoalDetailResponse(GoalResponse goal, List<TransactionResponse> transactions) {
}
