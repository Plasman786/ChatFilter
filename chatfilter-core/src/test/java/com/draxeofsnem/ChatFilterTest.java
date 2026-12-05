package com.draxeofsnem;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ChatFilterTest {
    private static ChatFilter filter(String... terms) {
        return ChatFilter.fromBannedWords(List.of(terms));
    }

    @Test
    void blocksCaseInsensitiveWholeWords() {
        FilterResult result = filter("bad").check("That is BAD!");
        assertTrue(result.isBlocked());
        assertEquals("Message blocked: prohibited language detected.", result.getReason());
        assertEquals(1, result.getMatches().size());
    }

    @Test
    void doesNotMatchInsideAnotherWordByDefault() {
        assertFalse(filter("bad").check("badminton is a sport").isBlocked());
    }

    @Test
    void matchesAtPunctuationBoundaries() {
        assertTrue(filter("bad").check("That is bad-wording").isBlocked());
    }

    @Test
    void punctuationSeparatesLettersInsteadOfBeingDeleted() {
        assertFalse(filter("bad").check("b.a.d").isBlocked());
    }

    @Test
    void matchesPhrasesAcrossWhitespaceAndPunctuation() {
        assertTrue(filter("very bad").check("That was very, bad behaviour").isBlocked());
    }

    @Test
    void returnsOriginalUtf16Offsets() {
        String message = "Hey, BAD!";
        FilterMatch match = filter("bad").check(message).getMatches().getFirst();
        assertEquals(5, match.startIndexInclusive());
        assertEquals(8, match.endIndexExclusive());
        assertEquals("BAD", message.substring(
                match.startIndexInclusive(), match.endIndexExclusive()));
    }

    @Test
    void supportsUnicodeCompatibilityCharacters() {
        assertTrue(filter("bad").check("ＢＡＤ").isBlocked());
    }

    @Test
    void supportsNonAsciiRules() {
        assertTrue(filter("悪い").check("それは 悪い です").isBlocked());
    }

    @Test
    void supportsComposedAndDecomposedAccentedText() {
        assertTrue(filter("café").check("cafe\u0301").isBlocked());
    }

    @Test
    void caseSensitiveModeCanBeEnabled() {
        FilterConfig config = new FilterConfig(true, true, true);
        ChatFilter filter = new ChatFilter(
                List.of(new FilterRule("r1", "test", "Bad")), config);
        assertFalse(filter.check("bad").isBlocked());
        assertTrue(filter.check("Bad").isBlocked());
    }

    @Test
    void substringModeCanBeEnabled() {
        FilterConfig config = new FilterConfig(false, false, true);
        ChatFilter filter = new ChatFilter(
                List.of(new FilterRule("r1", "test", "bad")), config);
        assertTrue(filter.check("badminton").isBlocked());
    }

    @Test
    void findsOverlappingPatterns() {
        FilterConfig config = new FilterConfig(false, false, true);
        ChatFilter filter = new ChatFilter(List.of(
                new FilterRule("he", "test", "he"),
                new FilterRule("she", "test", "she"),
                new FilterRule("hers", "test", "hers")
        ), config);

        FilterResult result = filter.check("ushers");
        assertTrue(result.isBlocked());
        assertEquals(3, result.getMatches().size());
    }

    @Test
    void preservesRuleMetadataWithoutExposingTheTerm() {
        ChatFilter filter = new ChatFilter(List.of(
                new FilterRule("rule-42", "harassment", "targeted phrase")
        ));
        FilterResult result = filter.check("That is a targeted phrase.");
        assertTrue(result.isBlocked());
        assertEquals("rule-42", result.getMatches().getFirst().ruleId());
        assertEquals("harassment", result.getMatches().getFirst().category());
        assertFalse(result.getReason().contains("targeted phrase"));
    }

    @Test
    void ignoresBlankLinesAndCommentsInWordLists() {
        ChatFilter filter = ChatFilter.fromBannedWords(
                List.of("", "   ", "# comment", "bad"));
        assertEquals(1, filter.getRuleCount());
        assertTrue(filter.check("bad").isBlocked());
    }

    @Test
    void emptyRuleListAllowsEveryMessage() {
        ChatFilter filter = ChatFilter.fromBannedWords(List.of());
        assertFalse(filter.check("ordinary message").isBlocked());
        assertEquals(0, filter.getRuleCount());
    }

    @Test
    void emptyMessageIsAllowed() {
        assertFalse(filter("bad").check("").isBlocked());
    }

    @Test
    void nullMessageIsRejectedExplicitly() {
        ChatFilter filter = filter("bad");
        assertThrows(NullPointerException.class, () -> filter.check(null));
    }

    @Test
    void buildsMoreThanTheOldFixedTrieCapacity() {
        List<String> terms = java.util.stream.IntStream.range(0, 10_000)
                .mapToObj(index -> "ruleword" + index)
                .toList();
        ChatFilter filter = filter(terms.toArray(String[]::new));
        assertTrue(filter.check("A ruleword9999 appears here.").isBlocked());
    }
}
