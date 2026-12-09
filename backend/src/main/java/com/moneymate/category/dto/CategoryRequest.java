package com.moneymate.category.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** The type is only needed when creating; it cannot be changed later because transactions are tied to it. */
public record CategoryRequest(
        @NotBlank(message = "Name is required") @Size(max = 80, message = "Name can be at most 80 characters") String name,
        @Pattern(regexp = "^(INCOME|EXPENSE)$", message = "Type must be INCOME or EXPENSE") String type,
        @Size(max = 50, message = "Icon can be at most 50 characters") String icon,
        @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "Color must look like #1A2B3C") String color) {
}
