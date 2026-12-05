package com.draxeofsnem;

import java.text.BreakIterator;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** Shared Unicode normalisation for rule terms and incoming messages. */
public final class TextNormaliser {
    private TextNormaliser() {
    }

    static NormalizedText normalizeMessage(String input, FilterConfig config) {
        return normalize(input, config);
    }

    static int[] normalizePattern(String input, FilterConfig config) {
        NormalizedText normalized = normalize(input, config);
        int start = 0;
        int end = normalized.codePoints.length;

        while (start < end && normalized.codePoints[start] == ' ') {
            start++;
        }
        while (end > start && normalized.codePoints[end - 1] == ' ') {
            end--;
        }
        if (start == end) {
            throw new IllegalArgumentException("A rule must contain at least one letter or number");
        }

        int[] result = new int[end - start];
        System.arraycopy(normalized.codePoints, start, result, 0, result.length);
        return result;
    }

    private static NormalizedText normalize(String input, FilterConfig config) {
        Objects.requireNonNull(input, "input must not be null");
        Objects.requireNonNull(config, "config must not be null");

        List<Integer> codePoints = new ArrayList<>();
        List<Integer> originalStarts = new ArrayList<>();
        List<Integer> originalEnds = new ArrayList<>();

        BreakIterator iterator = BreakIterator.getCharacterInstance(Locale.ROOT);
        iterator.setText(input);

        int clusterStart = iterator.first();
        for (int clusterEnd = iterator.next();
             clusterEnd != BreakIterator.DONE;
             clusterStart = clusterEnd, clusterEnd = iterator.next()) {

            String cluster = input.substring(clusterStart, clusterEnd);
            if (config.unicodeCompatibilityNormalization()) {
                cluster = Normalizer.normalize(cluster, Normalizer.Form.NFKC);
            }
            if (!config.caseSensitive()) {
                cluster = cluster.toLowerCase(Locale.ROOT);
            }

            int[] clusterCodePoints = cluster.codePoints().toArray();
            for (int codePoint : clusterCodePoints) {
                append(codePoint, clusterStart, clusterEnd,
                        codePoints, originalStarts, originalEnds);
            }
        }

        return new NormalizedText(
                toIntArray(codePoints),
                toIntArray(originalStarts),
                toIntArray(originalEnds)
        );
    }

    private static void append(
            int codePoint,
            int originalStart,
            int originalEnd,
            List<Integer> codePoints,
            List<Integer> originalStarts,
            List<Integer> originalEnds
    ) {
        if (isWordCodePoint(codePoint)) {
            codePoints.add(codePoint);
            originalStarts.add(originalStart);
            originalEnds.add(originalEnd);
            return;
        }

        // All whitespace/punctuation runs become one separator. This keeps
        // word boundaries while allowing phrases to span normal punctuation.
        int lastIndex = codePoints.size() - 1;
        if (lastIndex >= 0 && codePoints.get(lastIndex) == ' ') {
            originalEnds.set(lastIndex, originalEnd);
        } else {
            codePoints.add((int) ' ');
            originalStarts.add(originalStart);
            originalEnds.add(originalEnd);
        }
    }

    static boolean isWordCodePoint(int codePoint) {
        if (Character.isLetterOrDigit(codePoint)) {
            return true;
        }
        int type = Character.getType(codePoint);
        return type == Character.NON_SPACING_MARK
                || type == Character.COMBINING_SPACING_MARK
                || type == Character.ENCLOSING_MARK
                || type == Character.CONNECTOR_PUNCTUATION;
    }

    private static int[] toIntArray(List<Integer> values) {
        int[] result = new int[values.size()];
        for (int i = 0; i < values.size(); i++) {
            result[i] = values.get(i);
        }
        return result;
    }

    static final class NormalizedText {
        final int[] codePoints;
        final int[] originalStarts;
        final int[] originalEnds;

        NormalizedText(int[] codePoints, int[] originalStarts, int[] originalEnds) {
            this.codePoints = codePoints;
            this.originalStarts = originalStarts;
            this.originalEnds = originalEnds;
        }
    }
}
