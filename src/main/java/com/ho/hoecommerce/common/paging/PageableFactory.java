package com.ho.hoecommerce.common.paging;

import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public final class PageableFactory {
    private PageableFactory() {
    }

    public static Pageable of(int page, int size, String sort, Map<String, String> allowedFields) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 200);

        if (sort == null || sort.isBlank()) {
            return PageRequest.of(safePage - 1, safeSize);
        }

        String[] parts = sort.split(",", 2);
        String rawField = parts[0].trim();
        String mappedField = allowedFields.get(rawField);
        if (mappedField == null) {
            return PageRequest.of(safePage - 1, safeSize);
        }

        Sort.Direction direction = Sort.Direction.ASC;
        if (parts.length == 2) {
            String dir = parts[1].trim().toLowerCase();
            if ("desc".equals(dir)) {
                direction = Sort.Direction.DESC;
            }
        }

        return PageRequest.of(safePage - 1, safeSize, Sort.by(direction, mappedField));
    }
}

