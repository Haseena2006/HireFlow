package com.hireflow.util;

import com.hireflow.exception.BadRequestException;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/** Builds safe {@link Pageable}s: size is capped and only whitelisted sort fields are accepted. */
public final class PageUtil {

    public static final int MAX_SIZE = 100;

    private PageUtil() { }

    public static Pageable of(int page, int size, String sort, Set<String> allowedFields,
                              String defaultField, Sort.Direction defaultDirection) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_SIZE);
        String field = defaultField;
        Sort.Direction direction = defaultDirection;
        if (sort != null && !sort.isBlank()) {
            String[] parts = sort.split(",");
            field = parts[0].trim();
            if (!allowedFields.contains(field)) {
                throw new BadRequestException("Cannot sort by '" + field + "'");
            }
            if (parts.length > 1 && !parts[1].isBlank()) {
                String dir = parts[1].trim().toLowerCase();
                if (dir.equals("asc")) {
                    direction = Sort.Direction.ASC;
                } else if (dir.equals("desc")) {
                    direction = Sort.Direction.DESC;
                } else {
                    throw new BadRequestException("Sort direction must be asc or desc");
                }
            }
        }
        Sort order = Sort.by(direction, field).and(Sort.by(Sort.Direction.DESC, "id"));
        return PageRequest.of(safePage, safeSize, order);
    }
}
