package com.draxeofsnem;

import java.util.Objects;

/** A literal word or phrase that should cause a message to be blocked. */
public record FilterRule(String id, String category, String term) {
    public FilterRule {
        id = requireText(id, "id");
        category = requireText(category, "category");
        term = requireText(term, "term");
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field + " must not be null");
        String trimmed = value.strip();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return trimmed;
    }
}
