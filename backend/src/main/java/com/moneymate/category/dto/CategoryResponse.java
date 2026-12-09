package com.moneymate.category.dto;

import com.moneymate.category.entity.Category;

public record CategoryResponse(Long id, String name, String type, String icon, String color,
                               boolean isDefault, boolean isSystem, boolean isArchived) {

    public static CategoryResponse from(Category category) {
        return new CategoryResponse(category.getId(), category.getName(), category.getType(), category.getIcon(),
                category.getColor(), category.isDefaultCategory(), category.isSystem(), category.isArchived());
    }
}
