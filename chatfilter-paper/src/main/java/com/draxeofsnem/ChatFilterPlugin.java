package com.draxeofsnem;

import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.logging.Level;

/** Paper entry point. All filtering logic remains in the platform-neutral core. */
public final class ChatFilterPlugin extends JavaPlugin {
    private ChatFilter chatFilter;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        if (!getDataFolder().exists() && !getDataFolder().mkdirs()) {
            getLogger().severe("Could not create the ChatFilter plugin directory.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        File wordList = new File(getDataFolder(), "banned.txt");
        if (!wordList.exists()) {
            saveResource("banned.txt", false);
        }

        try {
            List<String> lines = Files.readAllLines(wordList.toPath(), StandardCharsets.UTF_8);
            chatFilter = ChatFilter.fromBannedWords(lines);
        } catch (IOException | IllegalArgumentException exception) {
            getLogger().log(Level.SEVERE, "Could not load banned.txt; disabling ChatFilter.", exception);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        if (chatFilter.getRuleCount() == 0) {
            getLogger().warning("No filtering rules were loaded. All messages will be allowed.");
        }

        getServer().getPluginManager().registerEvents(
                new ChatListener(this, chatFilter), this);
        getLogger().info("ChatFilter enabled with " + chatFilter.getRuleCount() + " rules.");
    }

    String blockedMessage() {
        return getConfig().getString(
                "blocked-message",
                "Message blocked: prohibited language detected."
        );
    }

    boolean shouldLogBlockedMessages() {
        return getConfig().getBoolean("log-blocked-messages", true);
    }
}
