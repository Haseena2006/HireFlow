package com.hireflow.util;

/** Helpers for building LIKE patterns safely. */
public final class SpecUtil {

    public static final char ESCAPE = '\\';

    private SpecUtil() { }

    /** Lower-cased, wildcard-escaped "contains" pattern. */
    public static String contains(String raw) {
        String s = raw.trim().toLowerCase()
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + s + "%";
    }

    public static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }
}
