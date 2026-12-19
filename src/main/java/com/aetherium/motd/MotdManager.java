package com.aetherium.motd;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public final class MotdManager {
    private final JavaPlugin plugin;
    private String activeProfile;
    private List<String> lines = List.of();
    private List<Component> components = List.of();
    private Map<String, String> emojiAliases = Map.of();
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

        Map<String, String> templates = loadTemplates(plugin.getConfig().getConfigurationSection("templates"));
        if (profile != null) {
            templates.putAll(loadTemplates(profile.getConfigurationSection("templates")));
        }

        List<String> configuredLines = profile == null ? List.of() : profile.getStringList("lines");
        List<String> expandedLines = new ArrayList<>(configuredLines.size());
        for (String line : configuredLines) {
            expandedLines.add(MotdTemplateEngine.expand(line, templates));
        }
        lines = Collections.unmodifiableList(expandedLines);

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

        List<Component> parsed = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            String original = lines.get(i);
            String prepared = emojisEnabled ? EmojiRegistry.replaceAliases(original, emojiAliases) : original;
            try {
                parsed.add(MotdFormatter.parse(prepared));
            } catch (RuntimeException exception) {
                plugin.getLogger().warning("Formato MiniMessage inválido en el perfil '" + activeProfile
                        + "', línea " + (i + 1) + ". Se mostrará como texto plano.");
                parsed.add(Component.text(prepared));
            }
        }
        components = List.copyOf(parsed);
    }

    private Map<String, String> loadTemplates(ConfigurationSection section) {
        Map<String, String> result = new HashMap<>();
        if (section == null) return result;
        for (String key : section.getKeys(false)) {
            String value = section.getString(key);
            if (key.matches("[a-zA-Z0-9_-]{1,32}") && value != null) {
                result.put(key, value);
            } else {
                plugin.getLogger().warning("Plantilla MOTD ignorada por nombre o valor inválido: " + key);
            }
        }
        return result;
    }

    public boolean selectProfile(String profileName) {
        if (profileName == null || !profileName.matches("[a-zA-Z0-9_-]{1,32}")) return false;
        String normalizedName = profileName.toLowerCase(Locale.ROOT);
        if (plugin.getConfig().getConfigurationSection("profiles." + normalizedName) == null) return false;

        plugin.getConfig().set("settings.active-profile", normalizedName);
        plugin.saveConfig();
        reload();
        return true;
    }


    public boolean createProfile(String profileName) {
        if (!isValidProfileName(profileName)) return false;
        String normalizedName = profileName.toLowerCase(Locale.ROOT);
        if (plugin.getConfig().getConfigurationSection("profiles." + normalizedName) != null) return false;

        ConfigurationSection source = plugin.getConfig().getConfigurationSection("profiles." + activeProfile);
        if (source == null) return false;
        ConfigurationSection target = plugin.getConfig().createSection("profiles." + normalizedName);
        copySection(source, target);
        plugin.saveConfig();
        return true;
    }

    public boolean deleteProfile(String profileName) {
        if (!isValidProfileName(profileName)) return false;
        String normalizedName = profileName.toLowerCase(Locale.ROOT);
        if (normalizedName.equals("celestial") || normalizedName.equalsIgnoreCase(activeProfile)) return false;
        if (plugin.getConfig().getConfigurationSection("profiles." + normalizedName) == null) return false;

        plugin.getConfig().set("profiles." + normalizedName, null);
        plugin.saveConfig();
        return true;
    }

    private boolean isValidProfileName(String profileName) {
        return profileName != null && profileName.matches("[a-zA-Z0-9_-]{1,32}");
    }

    private void copySection(ConfigurationSection source, ConfigurationSection target) {
        for (String key : source.getKeys(false)) {
            ConfigurationSection child = source.getConfigurationSection(key);
            if (child != null) {
                copySection(child, target.createSection(key));
            } else {
                target.set(key, source.get(key));
            }
        }
    }


    public boolean setLine(int lineNumber, String value) {
        List<String> configured = getConfiguredActiveLines();
        if (lineNumber < 1 || lineNumber > configured.size() || value == null || value.isBlank()) return false;
        configured.set(lineNumber - 1, value);
        plugin.getConfig().set("profiles." + activeProfile + ".lines", configured);
        saveAndReload();
        return true;
    }

    public boolean addLine(String value) {
        if (value == null || value.isBlank()) return false;
        List<String> configured = getConfiguredActiveLines();
        configured.add(value);
        plugin.getConfig().set("profiles." + activeProfile + ".lines", configured);
        saveAndReload();
        return true;
    }

    public boolean removeLine(int lineNumber) {
        List<String> configured = getConfiguredActiveLines();
        if (lineNumber < 1 || lineNumber > configured.size()) return false;
        configured.remove(lineNumber - 1);
        plugin.getConfig().set("profiles." + activeProfile + ".lines", configured);
        saveAndReload();
        return true;
    }

    public boolean setTemplate(String name, String value, boolean profileOnly) {
        if (!isValidProfileName(name) || value == null || value.isBlank()) return false;
        String path = profileOnly ? "profiles." + activeProfile + ".templates." + name : "templates." + name;
        plugin.getConfig().set(path, value);
        saveAndReload();
        return true;
    }

    public boolean deleteTemplate(String name, boolean profileOnly) {
        if (!isValidProfileName(name)) return false;
        String path = profileOnly ? "profiles." + activeProfile + ".templates." + name : "templates." + name;
        if (!plugin.getConfig().contains(path)) return false;
        plugin.getConfig().set(path, null);
        saveAndReload();
        return true;
    }

    private List<String> getConfiguredActiveLines() {
        return new ArrayList<>(plugin.getConfig().getStringList("profiles." + activeProfile + ".lines"));
    }

    private void saveAndReload() {
        plugin.saveConfig();
        reload();
    }

    public Set<String> getAvailableProfiles() {
        ConfigurationSection profiles = plugin.getConfig().getConfigurationSection("profiles");
        if (profiles == null) return Set.of();
        return Collections.unmodifiableSet(new TreeSet<>(profiles.getKeys(false)));
    }

    public boolean isEnabled() { return enabled; }
    public String getActiveProfile() { return activeProfile; }
    public List<String> getLines() { return lines; }
    public List<Component> getComponents() { return components; }

    /**
     * Resolves live values for every server-list ping. Unknown markers are kept
     * intact so user-defined templates are not destroyed.
     */
    private Map<String, String> livePlaceholders() {
        Map<String, String> values = new HashMap<>();
        values.put("online", Integer.toString(Bukkit.getOnlinePlayers().size()));
        values.put("max_players", Integer.toString(Bukkit.getMaxPlayers()));
        values.put("world_count", Integer.toString(Bukkit.getWorlds().size()));
        values.put("server_version", Bukkit.getMinecraftVersion());
        values.put("core_status", pluginEnabled("AetheriumCore") ? "online" : "offline");
        values.put("worlds_status", pluginEnabled("AETHERIUM-WORLDS") ? "online" : "offline");
        values.put("event", plugin.getConfig().getString("event.name", ""));
        values.put("server_status", plugin.getConfig().getBoolean("maintenance.enabled", false) ? "maintenance" : "online");
        values.put("maintenance_reason", plugin.getConfig().getString("maintenance.reason", ""));
        values.put("maintenance_eta", plugin.getConfig().getString("maintenance.estimated-end", ""));
        if (plugin.getConfig().getBoolean("event.enabled", false)) {
            try {
                long seconds = java.time.Duration.between(java.time.Instant.now(),
                        java.time.OffsetDateTime.parse(plugin.getConfig().getString("event.starts-at", "")).toInstant()).getSeconds();
                if (seconds <= 0) values.put("countdown", plugin.getConfig().getString("event.started-text", "¡El evento ya comenzó!"));
                else values.put("countdown", (seconds / 86400) + "d " + ((seconds % 86400) / 3600) + "h " + ((seconds % 3600) / 60) + "m");
            } catch (RuntimeException exception) { values.put("countdown", "fecha-invalida"); }
        } else values.put("countdown", "");
        values.put("characters_status", pluginEnabled("AETHERIUM-CHARACTERS") ? "online" : "offline");
        values.put("divinidades_status", pluginEnabled("AETHERIUM-DIVINIDADES") ? "online" : "offline");
        MotdRuntimeStatus runtime = new MotdRuntimeStatus();
        for (String key : List.of("tps", "tps_5m", "tps_15m", "uptime", "ram_used", "ram_max",
                "worlds_list", "worlds_players", "modules_status")) {
            String value = runtime.placeholder(key);
            if (value != null) values.put(key, value);
        }
        return values;
    }

    private boolean pluginEnabled(String name) {
        return Bukkit.getPluginManager().isPluginEnabled(name);
    }

    public Component getMotdComponent() {
        if (lines.isEmpty()) return Component.empty();
        Map<String, String> live = livePlaceholders();
        Component combined = Component.empty();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) combined = combined.append(Component.newline());
            String resolved = MotdTemplateEngine.expand(lines.get(i), live);
            String prepared = emojisEnabled ? EmojiRegistry.replaceAliases(resolved, emojiAliases) : resolved;
            try {
                combined = combined.append(MotdFormatter.parse(prepared));
            } catch (RuntimeException exception) {
                combined = combined.append(Component.text(prepared));
            }
        }
        return combined;
    }
}
