package com.moneymate.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ResetPasswordRequest(
        @NotBlank(message = "Email is required") String email,
        @NotBlank(message = "Code is required") @Pattern(regexp = "^\\d{6}$", message = "Code must be 6 digits") String otp,
        @NotBlank(message = "New password is required")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,72}$",
                message = "Password must be 8-72 characters with at least one letter and one digit") String newPassword) {
}
