package com.moneymate.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record VerifyOtpRequest(
        @NotBlank(message = "Email is required") String email,
        @NotBlank(message = "Code is required") @Pattern(regexp = "^\\d{6}$", message = "Code must be 6 digits") String otp) {
}
