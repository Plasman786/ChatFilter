package com.draxeofsnem;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Adapts Paper chat events to the platform-independent ChatFilter library. */
public final class ChatListener implements Listener {
    private final ChatFilterPlugin plugin;
    private final ChatFilter filter;

    public ChatListener(ChatFilterPlugin plugin, ChatFilter filter) {
        this.plugin = plugin;
        this.filter = filter;
    }

    @EventHandler
    public void onPlayerChat(AsyncChatEvent event) {
        String message = PlainTextComponentSerializer.plainText()
                .serialize(event.message());
        FilterResult result = filter.check(message);

        if (!result.isBlocked()) {
            return;
        }

        event.setCancelled(true);
        UUID playerId = event.getPlayer().getUniqueId();
        Runnable feedbackAndLogging = () -> handleBlockedMessage(playerId, result);

        // AsyncChatEvent may be fired from a network thread. Bukkit player
        // interaction and plugin logging are therefore scheduled on the server
        // thread when the event is asynchronous.
        if (event.isAsynchronous()) {
            plugin.getServer().getScheduler().runTask(plugin, feedbackAndLogging);
        } else {
            feedbackAndLogging.run();
        }
    }

    private void handleBlockedMessage(UUID playerId, FilterResult result) {
        Player player = plugin.getServer().getPlayer(playerId);
        if (player != null) {
            player.sendMessage(Component.text(plugin.blockedMessage()));
        }

        if (plugin.shouldLogBlockedMessages()) {
            Set<String> ruleIds = result.getMatches().stream()
                    .map(FilterMatch::ruleId)
                    .collect(Collectors.toSet());
            Set<String> categories = result.getMatches().stream()
                    .map(FilterMatch::category)
                    .collect(Collectors.toSet());
            plugin.getLogger().info("Blocked chat message from " + playerId
                    + " (rules=" + ruleIds + ", categories=" + categories + ").");
        }
    }
}
