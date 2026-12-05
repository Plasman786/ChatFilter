# Paper adapter

The `chatfilter-paper` module is a thin adapter around `chatfilter-core`.

## Build

```bash
mvn -pl chatfilter-paper -am package
```

Install `chatfilter-paper/target/chatfilter-paper-1.1.0.jar` in the server's `plugins` folder and restart.

## Runtime files

At first startup the plugin copies the packaged default `banned.txt` and `config.yml` into `plugins/ChatFilter/`. Existing files are not overwritten on later startup.

- `banned.txt`: one literal word or phrase per line; comments begin with `#`.
- `config.yml`: player-facing blocked-message text and whether metadata should be logged.

Restart the server after changing the banned list.

## Event handling

The Paper adapter extracts plain text from `AsyncChatEvent`, evaluates it with the core filter and cancels the event when a match is found. Paper documents that `AsyncChatEvent` is normally asynchronous for player-originated packets and may also be fired synchronously when triggered by a plugin. The adapter checks `event.isAsynchronous()` and schedules player messaging and logging on the main thread when required.

The adapter logs only the sender UUID, rule IDs and categories by default; it does not write the original message contents to a moderation log.
