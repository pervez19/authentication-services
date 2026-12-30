package com.mycompany.authenticationservices.filter;

import lombok.Data;
import lombok.EqualsAndHashCode;

/** The users list: {@code ?search=&roleId=&createdAtFrom=&createdAtTo=} (+ paging). */
@Data
@EqualsAndHashCode(callSuper = true)
public class UserFilter extends CreatedAtFilter {
    /** Matches no role id, so the query reads it as "any role". */
    public static final long ANY_ROLE = 0;

    /** Only users who have this role. Empty = no filter. */
    private Long roleId;

    public long roleIdOrAny() {
        return roleId == null ? ANY_ROLE : roleId;
    }
}
