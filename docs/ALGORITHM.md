# Aho–Corasick and matching details

## Why Aho–Corasick?

A chat filter typically checks every message against many literal words and phrases. Searching each rule independently repeats work over the same message. Aho–Corasick shares common prefixes in a trie and uses failure links to continue scanning efficiently when a path does not match.

## 1. Trie construction

Each node represents a prefix. An outgoing edge is keyed by a Unicode code point. When a rule reaches its final node, that node records the index of the rule.

The implementation uses dynamically allocated nodes and maps of outgoing transitions. It does not reserve a fixed-size ASCII table or allocate output lists for unused nodes.

## 2. Failure links

A failure link points to the longest suffix of the current trie path that is also a trie prefix. Failure links are built breadth-first so that the failure link of a node's parent is already known.

When an input code point has no transition from the current node, the scanner follows failure links until it finds a transition or returns to the root.

## 3. Output inheritance

A pattern can finish at a node whose failure link points to another terminal node. The longer pattern and its suffix pattern must both be reported. During BFS construction, the node inherits the output indices from its failure target. This is what allows overlapping and suffix matches to be found in one pass.

## 4. Complexity

Let:

- `P` be the total number of code points across all patterns;
- `N` be the number of code points in the normalised message;
- `Z` be the number of matches reported.

Trie construction stores nodes for distinct prefixes and transition entries for trie edges. With hash-map transitions, lookup is expected constant time. Failure-link construction is linear in trie edges under expected constant-time map operations, plus the cost of inherited output references. A search is expected `O(N + Z)` and uses no per-message automaton rebuild.

## 5. Normalisation

Patterns and messages pass through the same normalisation pipeline:

1. Segment input into character clusters.
2. Apply Unicode NFKC when enabled.
3. Apply locale-independent lowercase conversion when case sensitivity is disabled.
4. Preserve letters, digits, combining marks and connector punctuation.
5. Convert punctuation and whitespace runs into one separator.

Punctuation is not deleted. Consequently `b.a.d` is not treated as `bad`. Phrases can match across punctuation or whitespace separators, e.g. `very, bad` can match `very bad`.

The message normaliser records a mapping from every normalised code point back to its original UTF-16 start and end offsets. This lets the result report positions in the original message even when normalisation changes a character's representation.

## 6. Whole-word matching

With the default `wholeWordOnly` setting, a candidate is accepted only when the code point immediately before and after it is not a letter, digit, combining mark or connector punctuation. This prevents `bad` from matching inside `badminton` while allowing a match next to spaces and punctuation.

## 7. Concurrency

The trie and failure links are built once in the constructor and are not modified by searches. A `ChatFilter` instance can therefore be reused across message-handling threads. Rule reloads should build a new instance and then atomically replace the application's reference rather than mutating a running matcher.

## 8. Languages without whitespace-delimited words

The default boundary rule is suitable for ordinary whitespace-delimited words and phrases. It is not a linguistic word segmenter. Japanese and Chinese text often places adjacent words without spaces, so `wholeWordOnly=true` may not match a term embedded in a sentence. Applications using those languages can choose substring mode or provide a tokenizer-based preprocessing layer. A tokenizer is deliberately not bundled into this small first release.
