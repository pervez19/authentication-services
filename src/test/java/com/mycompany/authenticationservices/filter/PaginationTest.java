package com.mycompany.authenticationservices.filter;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class PaginationTest {

    private static final Set<String> ALLOWED = Set.of("name", "createdAt");

    @Test
    void sortsOnAnAllowedFieldInTheRequestedDirection() {
        Pagination query = new Pagination();
        query.setSortBy("name");
        query.setSortDirection("asc");

        Sort.Order order = query.toPageable(ALLOWED, "createdAt").getSort().getOrderFor("name");

        assertThat(order).isNotNull();
        assertThat(order.getDirection()).isEqualTo(Sort.Direction.ASC);
    }

    @Test
    void unknownSortFieldFallsBackToTheDefault() {
        Pagination query = new Pagination();
        query.setSortBy("accountId"); // not allowed: must not be sortable

        Pageable pageable = query.toPageable(ALLOWED, "createdAt");

        assertThat(pageable.getSort().getOrderFor("accountId")).isNull();
        assertThat(pageable.getSort().getOrderFor("createdAt")).isNotNull();
    }

    @Test
    void pageSizeIsKeptBetween1And100() {
        Pagination query = new Pagination();
        query.setPageSize(5000);
        query.setPageNo(-3);

        Pageable pageable = query.toPageable(ALLOWED, "createdAt");

        assertThat(pageable.getPageSize()).isEqualTo(100);
        assertThat(pageable.getPageNumber()).isZero();
    }

    @Test
    void searchWildcardsTypedByTheUserAreSearchedLiterally() {
        assertThat(pattern("  50%_Off ")).isEqualTo("%50!%!_off%");
        assertThat(pattern("wow!")).isEqualTo("%wow!!%");
        assertThat(pattern("a\\b")).isEqualTo("%a\\b%");
        assertThat(pattern("ac\u0000me")).isEqualTo("%acme%"); // PostgreSQL rejects NUL
        assertThat(pattern("\u0000")).isEqualTo("%%");
        assertThat(pattern("   ")).isEqualTo("%%");
        assertThat(pattern(null)).isEqualTo("%%");
    }

    private static String pattern(String search) {
        SearchFilter filter = new SearchFilter();
        filter.setSearch(search);
        return filter.searchPattern();
    }
}
