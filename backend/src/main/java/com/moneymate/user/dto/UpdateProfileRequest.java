package com.moneymate.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @NotBlank(message = "Name is required") @Size(max = 100, message = "Name can be at most 100 characters") String fullName,
        @NotBlank(message = "Base currency is required") @Pattern(regexp = "^[A-Z]{3}$", message = "Use a 3-letter currency code") String baseCurrency,
        @NotBlank(message = "Theme is required") @Pattern(regexp = "^(LIGHT|DARK|SYSTEM)$", message = "Theme must be LIGHT, DARK or SYSTEM") String theme) {
}
