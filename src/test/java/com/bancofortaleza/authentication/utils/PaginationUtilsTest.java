package com.bancofortaleza.authentication.utils;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

class PaginationUtilsTest {

    @Test
    void fromHeadersUsesDefaultsWhenHeadersAreNull() {
        Pageable pageable = PaginationUtils.fromHeaders(null, null, Sort.by("id"));

        assertThat(pageable.getPageNumber()).isZero();
        assertThat(pageable.getPageSize()).isEqualTo(20);
        assertThat(pageable.getSort()).isEqualTo(Sort.by("id"));
    }

    @Test
    void fromHeadersConvertsOneBasedPageToZeroBasedIndex() {
        Pageable pageable = PaginationUtils.fromHeaders(3, 15, Sort.unsorted());

        assertThat(pageable.getPageNumber()).isEqualTo(2);
        assertThat(pageable.getPageSize()).isEqualTo(15);
    }

    @Test
    void fromHeadersUsesDefaultsForInvalidValues() {
        Pageable pageable = PaginationUtils.fromHeaders(0, 0, Sort.unsorted());

        assertThat(pageable.getPageNumber()).isZero();
        assertThat(pageable.getPageSize()).isEqualTo(20);
    }

    @Test
    void fromHeadersCapsPageSizeAtMaximum() {
        Pageable pageable = PaginationUtils.fromHeaders(1, 150, Sort.unsorted());

        assertThat(pageable.getPageSize()).isEqualTo(100);
    }
}
