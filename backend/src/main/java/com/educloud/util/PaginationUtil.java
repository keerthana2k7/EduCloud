package com.educloud.util;

import com.educloud.exception.BadRequestException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Map;

/**
 * Builds safe {@link Pageable} instances with bounded page sizes and an explicit
 * sort-field allowlist to prevent invalid property errors or abusive page sizes.
 */
public final class PaginationUtil {

    private static final int MAX_PAGE_SIZE = 100;

    private PaginationUtil() {
    }

    public static Pageable toPageable(int page, int size, String sortBy, String sortDir,
                                      Map<String, String> allowedSortFields, String defaultSortProperty) {
        if (page < 0) {
            throw new BadRequestException("Page index must not be negative.");
        }
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);

        String property = defaultSortProperty;
        if (sortBy != null && !sortBy.isBlank()) {
            String mapped = allowedSortFields.get(sortBy.trim());
            if (mapped == null) {
                throw new BadRequestException("Unsupported sort field: " + sortBy);
            }
            property = mapped;
        }

        Sort.Direction direction = "desc".equalsIgnoreCase(sortDir)
                ? Sort.Direction.DESC
                : Sort.Direction.ASC;

        return PageRequest.of(page, safeSize, Sort.by(direction, property));
    }

    public static String normalizeSearch(String search) {
        if (search == null) {
            return null;
        }
        String trimmed = search.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
