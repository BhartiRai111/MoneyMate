package com.moneymate.auth.dto;

import jakarta.validation.constraints.NotBlank;

/** Body for resend-otp and forgot-password. */
public record EmailRequest(@NotBlank(message = "Email is required") String email) {
}
