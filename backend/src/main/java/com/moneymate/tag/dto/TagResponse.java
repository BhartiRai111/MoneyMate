package com.moneymate.tag.dto;

import com.moneymate.tag.entity.Tag;

public record TagResponse(Long id, String name, String color, long usageCount) {

    public static TagResponse from(Tag tag, long usageCount) {
        return new TagResponse(tag.getId(), tag.getName(), tag.getColor(), usageCount);
    }
}
