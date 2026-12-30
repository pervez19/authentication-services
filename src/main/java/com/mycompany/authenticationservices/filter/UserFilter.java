package com.mycompany.authenticationservices.filter;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/** The users list: {@code ?search=&roleId=&enabled=&createdAtFrom=&createdAtTo=} (+ paging). */
@Data
@EqualsAndHashCode(callSuper = true)
public class UserFilter extends CreatedAtFilter {
    /** Matches no role id, so the query reads it as "any role". */
    public static final long ANY_ROLE = 0;

    /** Only users who have this role. Empty = no filter. */
    private Long roleId;
    /** true = only active users, false = only deactivated ones. Empty = no filter. */
    private Boolean enabled;

    public long roleIdOrAny() {
        return roleId == null ? ANY_ROLE : roleId;
    }

    /** The enabled values to show. */
    public List<Boolean> enabledValues() {
        return enabled == null ? List.of(true, false) : List.of(enabled);
    }
}
