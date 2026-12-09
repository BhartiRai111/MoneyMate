package com.moneymate.auth.dto;

import com.moneymate.user.dto.UserResponse;

public record AuthResponse(String accessToken, long expiresIn, UserResponse user) {
}
