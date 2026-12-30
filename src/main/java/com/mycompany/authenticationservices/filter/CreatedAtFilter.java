package com.mycompany.authenticationservices.filter;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Adds {@code ?createdAtFrom=&createdAtTo=} to a list: epoch milliseconds, both included. Empty = no limit.
 * The client sends exact moments, not days, because only it knows the user's time zone.
 */
@Data
@EqualsAndHashCode(callSuper = true)
public abstract class CreatedAtFilter extends SearchFilter {
    private Long createdAtFrom;
    private Long createdAtTo;

    public long createdFromOrMin() {
        return createdAtFrom == null ? 0 : createdAtFrom;
    }

    public long createdToOrMax() {
        return createdAtTo == null ? Long.MAX_VALUE : createdAtTo;
    }
}
