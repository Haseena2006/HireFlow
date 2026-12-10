package com.hireflow.service.impl;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Normalises user supplied skill lists: trims, drops blanks and removes case-insensitive duplicates. */
final class Skills {

    private Skills() { }

    static List<String> normalise(List<String> raw) {
        if (raw == null) {
            return new ArrayList<>();
        }
        Map<String, String> unique = new LinkedHashMap<>();
        for (String s : raw) {
            if (s == null) {
                continue;
            }
            String trimmed = s.trim();
            if (!trimmed.isEmpty()) {
                unique.putIfAbsent(trimmed.toLowerCase(), trimmed);
            }
        }
        return new ArrayList<>(unique.values());
    }
}
