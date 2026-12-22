package com.mycompany.authenticationservices.filter;

import lombok.Data;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Set;

/**
 * Paging and sorting query parameters shared by every list filter:
 * {@code ?isPagedResult=true&pageNo=0&pageSize=10&sortBy=createdAt&sortDirection=DESC}.
 * isPagedResult=false returns the whole (filtered, sorted) list instead of one page.
 */
@Data
public class Pagination {

    private static final int MAX_PAGE_SIZE = 100;

    private Boolean isPagedResult = true;
    private Integer pageNo = 0;
    private Integer pageSize = 10;
    private String sortBy;
    private String sortDirection = "DESC";

    /** Paged unless the client explicitly sent isPagedResult=false. */
    public boolean pagedResult() {
        return !Boolean.FALSE.equals(isPagedResult);
    }

    public Pageable toPageable(Set<String> allowedSortFields, String defaultSortField) {
        int safePage = pageNo == null || pageNo < 0 ? 0 : pageNo;
        int safeSize = pageSize == null || pageSize < 1 ? 10 : Math.min(pageSize, MAX_PAGE_SIZE);
        return PageRequest.of(safePage, safeSize, toSort(allowedSortFields, defaultSortField));
    }

    /**
     * Only the fields in {@code allowedSortFields} may be sorted on; anything else falls back to
     * {@code defaultSortField}, so a client cannot sort on (and probe) columns we did not choose to expose.
     */
    public Sort toSort(Set<String> allowedSortFields, String defaultSortField) {
        String field = sortBy != null && allowedSortFields.contains(sortBy) ? sortBy : defaultSortField;
        Sort.Direction direction = "ASC".equalsIgnoreCase(sortDirection) ? Sort.Direction.ASC : Sort.Direction.DESC;
        // id as a tie-breaker keeps the order stable between pages when many rows share the same value
        return Sort.by(direction, field).and(Sort.by(direction, "id"));
    }
}
