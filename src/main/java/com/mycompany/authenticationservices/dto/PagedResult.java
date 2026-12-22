package com.mycompany.authenticationservices.dto;

import com.mycompany.authenticationservices.mapper.EntityDtoMapper;
import com.mycompany.authenticationservices.mapper.ListResultBuilder;
import lombok.Data;
import lombok.experimental.Accessors;
import org.springframework.data.domain.Page;

import java.util.List;

/** One page of a list (sent when isPagedResult=true). */
@Data
@Accessors(chain = true)
public class PagedResult<T> {
    private List<T> content;
    private Integer currentPage;
    private Integer pageSize;
    private Integer totalPage;
    private Long totalRecord;

    public static <E, T> PagedResult<T> of(Page<E> page, EntityDtoMapper<E, T> mapper) {
        return new PagedResult<T>()
                .setContent(ListResultBuilder.build(page.getContent(), mapper))
                .setCurrentPage(page.getNumber())
                .setPageSize(page.getSize())
                .setTotalPage(page.getTotalPages())
                .setTotalRecord(page.getTotalElements());
    }
}
