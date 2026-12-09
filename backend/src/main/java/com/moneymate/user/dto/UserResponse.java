package com.moneymate.user.dto;

import com.moneymate.user.entity.User;

public record UserResponse(Long id, String fullName, String email, String baseCurrency, String theme, boolean emailVerified) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getFullName(), user.getEmail(),
                user.getBaseCurrency(), user.getTheme(), user.isEmailVerified());
    }
}
