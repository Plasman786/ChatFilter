package com.draxeofsnem;

import java.util.List;

/** Immutable outcome of checking a message. */
public final class FilterResult {
    private final boolean blocked;
    private final String reason;
    private final List<FilterMatch> matches;

    private FilterResult(boolean blocked, String reason, List<FilterMatch> matches) {
        this.blocked = blocked;
        this.reason = reason;
        this.matches = List.copyOf(matches);
    }

    static FilterResult allowed() {
        return new FilterResult(false, null, List.of());
    }

    static FilterResult blocked(List<FilterMatch> matches) {
        return new FilterResult(
                true,
                "Message blocked: prohibited language detected.",
                matches
        );
    }

    public boolean isBlocked() {
        return blocked;
    }

    /** Returns the generic explanation, or {@code null} when the message is allowed. */
    public String getReason() {
        return reason;
    }

    /** Returns immutable match metadata; prohibited terms are deliberately omitted. */
    public List<FilterMatch> getMatches() {
        return matches;
    }
}
