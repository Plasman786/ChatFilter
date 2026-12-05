package com.draxeofsnem;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Platform-independent message filter backed by an Aho-Corasick automaton.
 *
 * <p>Create one instance when an application loads its rules, then reuse that
 * instance for messages. The compiled automaton is immutable and safe for
 * concurrent checks.</p>
 */
public final class ChatFilter {
    private static final String DEFAULT_CATEGORY = "prohibited-language";

    private final List<FilterRule> rules;
    private final FilterConfig config;
    private final AhoCorasick automaton;

    public ChatFilter(Collection<FilterRule> rules) {
        this(rules, FilterConfig.defaults());
    }

    public ChatFilter(Collection<FilterRule> rules, FilterConfig config) {
        Objects.requireNonNull(rules, "rules must not be null");
        this.config = Objects.requireNonNull(config, "config must not be null");
        this.rules = List.copyOf(rules);

        List<int[]> patterns = new ArrayList<>(this.rules.size());
        for (FilterRule rule : this.rules) {
            Objects.requireNonNull(rule, "rules must not contain null entries");
            patterns.add(TextNormaliser.normalizePattern(rule.term(), config));
        }
        this.automaton = new AhoCorasick(patterns);
    }

    /**
     * Convenience factory for a plain one-term-per-line list. Blank lines and
     * lines beginning with {@code #} are ignored.
     */
    public static ChatFilter fromBannedWords(Collection<String> bannedWords) {
        Objects.requireNonNull(bannedWords, "bannedWords must not be null");
        List<FilterRule> rules = new ArrayList<>();
        int sequence = 0;
        for (String line : bannedWords) {
            if (line == null) {
                continue;
            }
            String term = line.strip();
            if (term.isEmpty() || term.startsWith("#")) {
                continue;
            }
            sequence++;
            rules.add(new FilterRule(
                    "word-%04d".formatted(sequence),
                    DEFAULT_CATEGORY,
                    term
            ));
        }
        return new ChatFilter(rules);
    }

    /** Checks a message and returns a structured decision. */
    public FilterResult check(String message) {
        Objects.requireNonNull(message, "message must not be null");
        if (message.isEmpty() || rules.isEmpty()) {
            return FilterResult.allowed();
        }

        TextNormaliser.NormalizedText normalized =
                TextNormaliser.normalizeMessage(message, config);
        List<FilterMatch> matches = new ArrayList<>();

        for (AhoCorasick.Match match : automaton.search(normalized.codePoints)) {
            if (config.wholeWordOnly() && !hasWordBoundaries(normalized.codePoints, match)) {
                continue;
            }

            FilterRule rule = rules.get(match.patternIndex());
            int originalStart = normalized.originalStarts[match.startIndexInclusive()];
            int originalEnd = normalized.originalEnds[match.endIndexExclusive() - 1];
            matches.add(new FilterMatch(
                    rule.id(),
                    rule.category(),
                    originalStart,
                    originalEnd
            ));
        }

        if (matches.isEmpty()) {
            return FilterResult.allowed();
        }

        matches.sort(Comparator
                .comparingInt(FilterMatch::startIndexInclusive)
                .thenComparingInt(FilterMatch::endIndexExclusive)
                .thenComparing(FilterMatch::ruleId));
        return FilterResult.blocked(matches);
    }

    private static boolean hasWordBoundaries(
            int[] text,
            AhoCorasick.Match match
    ) {
        int start = match.startIndexInclusive();
        int end = match.endIndexExclusive();

        boolean leftBoundary = start == 0
                || !TextNormaliser.isWordCodePoint(text[start - 1]);
        boolean rightBoundary = end == text.length
                || !TextNormaliser.isWordCodePoint(text[end]);
        return leftBoundary && rightBoundary;
    }

    public int getRuleCount() {
        return rules.size();
    }

    public FilterConfig getConfig() {
        return config;
    }
}
