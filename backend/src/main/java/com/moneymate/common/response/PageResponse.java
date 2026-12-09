package com.moneymate.common.response;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;

/** Our own page shape, so the JSON does not depend on Spring's Page serialisation. */
public record PageResponse<T>(List<T> items, int page, int size, long totalItems, int totalPages) {

    public static <E, T> PageResponse<T> from(Page<E> page, Function<E, T> mapper) {
        return new PageResponse<>(page.getContent().stream().map(mapper).toList(),
                page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }
}
