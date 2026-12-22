package com.mycompany.authenticationservices.filter;

import lombok.Data;
import lombok.EqualsAndHashCode;

/** {@code ?search=} (+ paging) for the users, roles and permissions lists. Empty search = no filter. */
@Data
@EqualsAndHashCode(callSuper = true)
public class SearchFilter extends Pagination {
    private String search;

    /**
     * "acme" -> "%acme%" for a case-insensitive "contains"; an empty search becomes "%%", which matches everything.
     * % and _ typed by the user are escaped with !, so they are searched for literally. Control characters are
     * dropped: PostgreSQL rejects a NUL byte. The pattern is always a bound parameter, so no SQL injection.
     */
    public String searchPattern() {
        String text = search == null ? "" : search.replaceAll("\\p{Cntrl}", "").trim();
        String escaped = text.toLowerCase()
                .replace("!", "!!") // first: the escape character itself
                .replace("%", "!%")
                .replace("_", "!_");
        return "%" + escaped + "%";
    }
}
