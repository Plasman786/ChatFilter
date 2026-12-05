# ChatFilter

ChatFilter is a reusable Java message-moderation library backed by the **Aho–Corasick** multi-pattern string-matching algorithm. It is designed to be embedded in applications such as Minecraft plugins, Discord bots and other Java-based messaging or networking applications.

The project has two Maven modules:

- **`chatfilter-core`** — platform-independent filtering logic. It does not depend on Paper, Bukkit, Discord or a server runtime.
- **`chatfilter-paper`** — a Paper plugin adapter that uses the core library to cancel prohibited chat messages.

The core library decides whether a message matches a configured rule and returns structured metadata. The application using it decides what to do with that result.

## Current behaviour

The default configuration:

| Behaviour | Default |
|---|---|
| Case sensitivity | Case-insensitive |
| Word boundaries | Required |
| Phrases | Supported |
| Unicode compatibility normalisation | NFKC enabled |
| Whitespace and punctuation | Act as separators; consecutive separators collapse to one |
| Matching algorithm | Aho–Corasick |
| Arbitrary regular expressions | Not included |
| Result | Block decision, generic reason and rule metadata |

Punctuation is treated as a separator, not deleted. For example, a rule for `very bad` can match `very, bad`, while a rule for `bad` does not match `b.a.d`. Whole-word matching prevents a rule for `bad` from matching `badminton` by default. Word boundaries are based on Unicode character categories, not a language-specific tokenizer. For languages that commonly omit spaces between words (for example Japanese or Chinese), set `wholeWordOnly` to `false` for substring matching or add a language-specific tokenizer in a future adapter.

## Project layout

```text
ChatFilter/
├── pom.xml
├── chatfilter-core/
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/draxeofsnem/
│       └── test/java/com/draxeofsnem/
├── chatfilter-paper/
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/draxeofsnem/
│       └── resources/
│           ├── plugin.yml
│           ├── config.yml
│           └── banned.txt
└── docs/
```

## Requirements

- JDK 21 or newer
- Apache Maven 3.9 or newer
- Internet access on the first Maven build to download dependencies

The Paper adapter targets Paper API `1.21.11-R0.1-SNAPSHOT` and declares Paper as a provided dependency. The core library itself has no third-party runtime dependencies.

## Build and test

From the repository root:

```bash
mvn clean verify
```

Run only the core test suite:

```bash
mvn -pl chatfilter-core test
```

Build the Paper plugin:

```bash
mvn -pl chatfilter-paper -am package
```

Expected artifacts:

```text
chatfilter-core/target/chatfilter-core-1.1.0.jar
chatfilter-paper/target/chatfilter-paper-1.1.0.jar
```

The Paper JAR shades the core module so a server administrator installs one plugin JAR. Paper itself is not bundled.

## Quick start: use the core library

Create rules and construct the filter once when your application loads its configuration:

```java
import com.draxeofsnem.ChatFilter;
import com.draxeofsnem.FilterMatch;
import com.draxeofsnem.FilterResult;
import com.draxeofsnem.FilterRule;

import java.util.List;

List<FilterRule> rules = List.of(
    new FilterRule("rule-001", "prohibited-language", "example phrase"),
    new FilterRule("rule-002", "prohibited-language", "another term")
);

ChatFilter filter = new ChatFilter(rules);

FilterResult result = filter.check(incomingMessage);
if (result.isBlocked()) {
    String reason = result.getReason();
    List<FilterMatch> matches = result.getMatches();
    // Reject/cancel the message in the host application.
}
```

For a simple one-term-per-line list:

```java
ChatFilter filter = ChatFilter.fromBannedWords(wordListLines);
FilterResult result = filter.check(message);

if (result.isBlocked()) {
    // Do not forward the message.
}
```

`FilterResult` deliberately does not include the prohibited term itself. Each `FilterMatch` contains the rule ID, category and start/end offsets in the original Java string. The end offset is exclusive and both offsets use Java UTF-16 indexing.

## Custom behaviour

The default settings are provided by `FilterConfig.defaults()`:

```java
FilterConfig config = FilterConfig.defaults();
ChatFilter filter = new ChatFilter(rules, config);
```

To enable case-sensitive matching or substring matching, supply a different configuration:

```java
FilterConfig config = new FilterConfig(
    true,  // caseSensitive
    false, // wholeWordOnly
    true   // unicodeCompatibilityNormalization
);
```

Avoid disabling whole-word matching unless substring detection is actually wanted; it can increase false positives.

## Paper plugin

Build the project and copy:

```text
chatfilter-paper/target/chatfilter-paper-1.1.0.jar
```

to the server's `plugins/` directory, then restart the server.

On first startup, the plugin creates:

```text
plugins/ChatFilter/
├── config.yml
└── banned.txt
```

Edit `banned.txt` with one word or phrase per line. Blank lines and lines beginning with `#` are ignored. The existing list is loaded at startup; restart the server after editing it.

`config.yml` supports:

```yaml
blocked-message: "Your message was blocked: prohibited language detected."
log-blocked-messages: true
```

The plugin logs the player's UUID, matching rule IDs and categories. It does **not** log the full original message. The player-facing reason is generic and does not reveal the matched term.

The Paper adapter handles `AsyncChatEvent`. If the event is asynchronous, player interaction and logging are scheduled on the server thread.

## Integration with other platforms

A Discord bot or another Java application should depend on `chatfilter-core`, not `chatfilter-paper`. The host integration should:

1. Load its own rules.
2. Construct one `ChatFilter` instance and reuse it.
3. Call `check(message)` before forwarding the message.
4. Reject the message when `isBlocked()` is true.
5. Decide how to display or log the generic reason and rule metadata.

The core does not send messages, cancel events, access users, write logs or depend on a platform API. Python and JavaScript programs cannot import a Java JAR directly; they would need an inter-process bridge or service adapter, which is outside this release's scope.

## Algorithm overview

Aho–Corasick builds a trie from all configured patterns, then calculates failure links with breadth-first search (BFS). During a scan, the automaton follows trie transitions and failure links rather than restarting a search at each character. Output inheritance allows suffix patterns to be reported at the same position, and the scanner returns overlapping matches.

For `N` input code points, `P` total pattern code points and `Z` matches, the expected search cost is `O(N + Z)` with hash-map transitions. Trie storage grows with the number of distinct prefixes rather than reserving a large fixed array. See [Algorithm and matching details](docs/ALGORITHM.md).

## Testing

The core tests cover:

- Case-insensitive and case-sensitive behaviour.
- Whole-word boundaries and substring mode.
- Phrases across punctuation.
- Punctuation not being silently deleted.
- Unicode NFKC compatibility forms.
- Non-ASCII words and combining marks.
- Overlapping patterns and failure-link outputs.
- Original-message offsets.
- Rule metadata and generic reasons.
- Empty lists and ignored comments.
- A rule set larger than the old fixed trie capacity.

## Limitations

- Rules are literal words or phrases. Arbitrary regex rules are not part of this release.
- Unicode normalisation and separators improve consistency but are not a complete detector for every deliberate spelling variation or homoglyph.
- No automatic language detection, AI moderation or semantic classification is performed.
- The core is a Java library. Other languages require an adapter.
- The Paper module currently targets the Paper API version declared in its POM.

## Licence

No repository licence has been selected in this implementation package. Do not assume the code is licensed for reuse, redistribution or modification until a licence is deliberately chosen and added.
