# Core library usage

## Build the core module

```bash
mvn -pl chatfilter-core clean test package
```

The resulting dependency is `chatfilter-core/target/chatfilter-core-1.1.0.jar`.

## Add rules programmatically

```java
List<FilterRule> rules = List.of(
    new FilterRule("rule-001", "prohibited-language", "some phrase"),
    new FilterRule("rule-002", "spam", "example spam text")
);
ChatFilter filter = new ChatFilter(rules);
```

Rule IDs should be stable identifiers from the host application's configuration. Categories are metadata for moderation logs and policy handling.

## Load a word list

```java
List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
ChatFilter filter = ChatFilter.fromBannedWords(lines);
```

The convenience loader ignores blank lines and lines whose first non-whitespace character is `#`. All loaded entries receive the `prohibited-language` category and sequential IDs such as `word-0001`.

## Handle a message

```java
FilterResult result = filter.check(message);
if (result.isBlocked()) {
    rejectMessage(result.getReason());
    audit(result.getMatches());
}
```

Do not construct a new `ChatFilter` for every message. Compile rules once and reuse the immutable instance.

## Reload rules

When configuration changes, load the new rules and construct a new filter. Replace the old filter reference only after construction succeeds. This avoids exposing a partially rebuilt automaton to message-handling threads.
