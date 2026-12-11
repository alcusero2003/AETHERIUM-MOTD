package com.aetherium.motd;

import net.kyori.adventure.text.Component;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class MotdManager {
    private final JavaPlugin plugin;
    private String activeProfile;
    private List<String> lines;
    private Map<String, String> emojiAliases;
    private boolean enabled;
    private boolean emojisEnabled;

    public MotdManager(JavaPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        enabled = plugin.getConfig().getBoolean("settings.enabled", true);
        activeProfile = plugin.getConfig().getString("settings.active-profile", "celestial");

        ConfigurationSection profile = plugin.getConfig().getConfigurationSection("profiles." + activeProfile);
        if (profile == null) {
            plugin.getLogger().warning("No existe el perfil '" + activeProfile + "'. Se usará 'celestial'.");
            activeProfile = "celestial";
            profile = plugin.getConfig().getConfigurationSection("profiles.celestial");
        }

        List<String> configuredLines = profile == null ? List.of() : profile.getStringList("lines");
        lines = Collections.unmodifiableList(new ArrayList<>(configuredLines));

        emojisEnabled = plugin.getConfig().getBoolean("emojis.enabled", true);
        ConfigurationSection aliases = plugin.getConfig().getConfigurationSection("emojis.aliases");
        if (aliases == null) {
            emojiAliases = Map.of();
        } else {
            Map<String, Object> values = aliases.getValues(false);
            Map<String, String> mapped = new HashMap<>();
            values.forEach((key, value) -> mapped.put(key, String.valueOf(value)));
            emojiAliases = Map.copyOf(mapped);
        }
    }

    public boolean selectProfile(String profileName) {
        if (profileName == null || !profileName.matches("[a-zA-Z0-9_-]+")) {
            return false;
        }

        String normalizedName = profileName.toLowerCase(Locale.ROOT);
        if (plugin.getConfig().getConfigurationSection("profiles." + normalizedName) == null) {
            return false;
        }

        plugin.getConfig().set("settings.active-profile", normalizedName);
        plugin.saveConfig();
        reload();
        return true;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public String getActiveProfile() {
        return activeProfile;
    }

    public List<String> getLines() {
        return lines;
    }

    public List<Component> getComponents() {
        List<Component> result = new ArrayList<>();
        for (String line : lines) {
            String prepared = emojisEnabled ? EmojiRegistry.replaceAliases(line, emojiAliases) : line;
            result.add(MotdFormatter.parse(prepared));
        }
        return result;
    }

    public Component getMotdComponent() {
        List<Component> components = getComponents();
        if (components.isEmpty()) return Component.empty();

        Component combined = components.get(0);
        for (int i = 1; i < components.size(); i++) {
            combined = combined.append(Component.newline()).append(components.get(i));
        }
        return combined;
    }
}
