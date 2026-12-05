package com.draxeofsnem;

/**
 * Controls how incoming messages and filtering rules are normalised and matched.
 *
 * <p>The defaults are intentionally conservative: matching ignores case,
 * requires complete word/phrase boundaries, and applies Unicode NFKC
 * normalisation. Punctuation and whitespace act as separators.</p>
 *
 * @param caseSensitive whether upper- and lower-case characters differ
 * @param wholeWordOnly whether a rule must occupy complete word boundaries
 * @param unicodeCompatibilityNormalization whether NFKC normalisation is applied
 */
public record FilterConfig(
        boolean caseSensitive,
        boolean wholeWordOnly,
        boolean unicodeCompatibilityNormalization
) {
    public static FilterConfig defaults() {
        return new FilterConfig(false, true, true);
    }
}
