package com.draxeofsnem;

/**
 * Describes a matched rule without exposing the prohibited term itself.
 * Offsets refer to the original Java string and use UTF-16 indices, with the
 * end offset exclusive (the same convention used by String.substring).
 */
public record FilterMatch(
        String ruleId,
        String category,
        int startIndexInclusive,
        int endIndexExclusive
) {
}
