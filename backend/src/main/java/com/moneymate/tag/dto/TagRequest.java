package com.moneymate.tag.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record TagRequest(
        @NotBlank(message = "Name is required") @Size(max = 40, message = "Name can be at most 40 characters") String name,
        @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "Color must look like #1A2B3C") String color) {
}
