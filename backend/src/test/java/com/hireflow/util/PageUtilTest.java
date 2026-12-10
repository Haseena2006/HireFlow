package com.hireflow.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.hireflow.exception.BadRequestException;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

class PageUtilTest {

    private static final Set<String> ALLOWED = Set.of("createdAt", "title");

    @Test
    void appliesDefaultsAndCapsSize() {
        Pageable p = PageUtil.of(-5, 10_000, null, ALLOWED, "createdAt", Sort.Direction.DESC);
        assertThat(p.getPageNumber()).isZero();
        assertThat(p.getPageSize()).isEqualTo(PageUtil.MAX_SIZE);
        assertThat(p.getSort().getOrderFor("createdAt").getDirection()).isEqualTo(Sort.Direction.DESC);
    }

    @Test
    void parsesFieldAndDirection() {
        Pageable p = PageUtil.of(2, 20, "title,asc", ALLOWED, "createdAt", Sort.Direction.DESC);
        assertThat(p.getSort().getOrderFor("title").getDirection()).isEqualTo(Sort.Direction.ASC);
        assertThat(p.getPageNumber()).isEqualTo(2);
    }

    @Test
    void rejectsNonWhitelistedSortField() {
        assertThatThrownBy(() -> PageUtil.of(0, 10, "passwordHash,asc", ALLOWED, "createdAt", Sort.Direction.DESC))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void rejectsInvalidDirection() {
        assertThatThrownBy(() -> PageUtil.of(0, 10, "title,sideways", ALLOWED, "createdAt", Sort.Direction.DESC))
                .isInstanceOf(BadRequestException.class);
    }
}
