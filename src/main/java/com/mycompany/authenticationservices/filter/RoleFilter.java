package com.mycompany.authenticationservices.filter;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/** The roles list: {@code ?search=&isDefault=&createdAtFrom=&createdAtTo=} (+ paging). */
@Data
@EqualsAndHashCode(callSuper = true)
public class RoleFilter extends CreatedAtFilter {
    /** true = only the roles created with the account, false = only the roles the account added. Empty = no filter. */
    private Boolean isDefault;

    /** The isDefault values to show. */
    public List<Boolean> defaultValues() {
        return isDefault == null ? List.of(true, false) : List.of(isDefault);
    }
}
