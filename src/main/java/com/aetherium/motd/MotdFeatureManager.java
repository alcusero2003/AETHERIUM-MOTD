package com.aetherium.motd;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.server.ServerListPingEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.lang.management.ManagementFactory;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Optional 0.6.0 MOTD runtime layer. Legacy profiles remain the fallback. */
public final class MotdFeatureManager {
    private static final MiniMessage MINI = MiniMessage.miniMessage();
    private static final Pattern PLACEHOLDER = Pattern.compile("%([a-zA-Z0-9_]+)%");
    private final JavaPlugin plugin;
    private final MotdManager legacyManager;
    private final long startedAt = ManagementFactory.getRuntimeMXBean().getStartTime();
    private List<File> icons = List.of();

    public MotdFeatureManager(JavaPlugin plugin, MotdManager legacyManager) {
        this.plugin = plugin;
        this.legacyManager = legacyManager;
        refreshIcons();
    }

    public boolean apply(ServerListPingEvent event) {
        if (plugin.getConfig().getBoolean("maintenance.enabled", false)) {
            String message = plugin.getConfig().getString("maintenance.motd",
                    "<red>✦ AETHERIUM está en mantenimiento ✦</red>");
            event.motd(parse(resolve(message)));
            return true;
        }

        if (!plugin.getConfig().getBoolean("rotation.enabled", false)) {
            applyIcon(event);
            String effect = plugin.getConfig().getString("effects.mode", "none");
            if (plugin.getConfig().getBoolean("effects.enabled", false)
                    && effect != null && !effect.equalsIgnoreCase("none")) {
                event.motd(renderLines(legacyManager.getLines(), effect));
                return true;
            }
            return false;
        }

        List<String> designs = plugin.getConfig().getStringList("rotation.designs");
        if (designs.isEmpty()) {
            applyIcon(event);
            return false;
        }
        int interval = Math.max(5, plugin.getConfig().getInt("rotation.interval-seconds", 30));
        int index = (int) Math.floorMod(Instant.now().getEpochSecond() / interval, designs.size());
        String selected = designs.get(index);
        ConfigurationSection design = plugin.getConfig().getConfigurationSection("designs." + selected);
        if (design == null) {
            plugin.getLogger().warning("Diseño MOTD inexistente en rotation.designs: " + selected);
            applyIcon(event);
            return false;
        }

        List<String> lines = design.getStringList("lines");
        String effect = design.getString("effect", plugin.getConfig().getString("effects.mode", "none"));
        event.motd(renderLines(lines, effect));
        applyIcon(event);
        return true;
    }

    private Component renderLines(List<String> lines, String effect) {
        Component motd = Component.empty();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) motd = motd.append(Component.newline());
            String line = applyEffect(resolve(lines.get(i)), effect);
            motd = motd.append(parse(line));
        }
        return motd;
    }

    private Component parse(String input) {
        try {
            return MINI.deserialize(input);
        } catch (RuntimeException exception) {
            plugin.getLogger().warning("MiniMessage inválido en el MOTD 0.6.0; se muestra como texto plano.");
            return Component.text(input);
        }
    }

    private String resolve(String input) {
        if (input == null) return "";
        Matcher matcher = PLACEHOLDER.matcher(input);
        StringBuffer result = new StringBuffer();
        while (matcher.find()) {
            String key = matcher.group(1).toLowerCase(Locale.ROOT);
            String value = switch (key) {
                case "online" -> Integer.toString(Bukkit.getOnlinePlayers().size());
                case "max_players" -> Integer.toString(Bukkit.getMaxPlayers());
                case "world_count" -> Integer.toString(Bukkit.getWorlds().size());
                case "server_version" -> Bukkit.getMinecraftVersion();
                case "tps" -> String.format(Locale.ROOT, "%.1f", Math.min(20.0, Bukkit.getTPS()[0]));
                case "uptime" -> formatDuration(Math.max(0L, System.currentTimeMillis() - startedAt));
                case "event" -> plugin.getConfig().getString("event.name", "");
                case "countdown" -> countdown();
                case "server_status" -> plugin.getConfig().getBoolean("maintenance.enabled", false) ? "maintenance" : "online";
                case "core_status" -> Bukkit.getPluginManager().isPluginEnabled("AetheriumCore") ? "online" : "offline";
                case "worlds_status" -> Bukkit.getPluginManager().isPluginEnabled("AETHERIUM-WORLDS") ? "online" : "offline";
                default -> matcher.group();
            };
            matcher.appendReplacement(result, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    private String countdown() {
        if (!plugin.getConfig().getBoolean("event.enabled", false)) return "";
        String target = plugin.getConfig().getString("event.starts-at", "");
        try {
            Instant instant = OffsetDateTime.parse(target).toInstant();
            long seconds = Duration.between(Instant.now(), instant).getSeconds();
            if (seconds <= 0) return plugin.getConfig().getString("event.started-text", "¡El evento ya comenzó!");
            long days = TimeUnit.SECONDS.toDays(seconds);
            long hours = TimeUnit.SECONDS.toHours(seconds) % 24;
            long minutes = TimeUnit.SECONDS.toMinutes(seconds) % 60;
            return days + "d " + hours + "h " + minutes + "m";
        } catch (DateTimeParseException exception) {
            return "fecha-invalida";
        }
    }

    private String formatDuration(long millis) {
        long seconds = TimeUnit.MILLISECONDS.toSeconds(millis);
        long days = seconds / 86400;
        long hours = (seconds % 86400) / 3600;
        long minutes = (seconds % 3600) / 60;
        return days + "d " + hours + "h " + minutes + "m";
    }

    private String applyEffect(String line, String effect) {
        if (!plugin.getConfig().getBoolean("effects.enabled", true) || effect == null) return line;
        String gradient = switch (effect.toLowerCase(Locale.ROOT)) {
            case "celestial" -> "<gradient:#7542A8:#E8C76F>" + line + "</gradient>";
            case "demonic" -> "<gradient:#4A090D:#E34B36>" + line + "</gradient>";
            case "astral" -> "<gradient:#172554:#A78BFA>" + line + "</gradient>";
            case "aurora" -> "<gradient:#0F766E:#A3E635>" + line + "</gradient>";
            case "imperial" -> "<gradient:#8C5DB5:#F1D27A>" + line + "</gradient>";
            default -> line;
        };
        return gradient;
    }

    private void refreshIcons() {
        File folder = new File(plugin.getDataFolder(), "icons");
        if (!folder.exists() && !folder.mkdirs()) {
            plugin.getLogger().warning("No se pudo crear la carpeta icons.");
            icons = List.of();
            return;
        }
        File[] files = folder.listFiles(file -> file.isFile()
                && (file.getName().toLowerCase(Locale.ROOT).endsWith(".png")
                || file.getName().toLowerCase(Locale.ROOT).endsWith(".jpg")));
        List<File> found = new ArrayList<>();
        if (files != null) {
            for (File file : files) found.add(file);
        }
        found.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
        icons = List.copyOf(found);
    }

    private void applyIcon(ServerListPingEvent event) {
        if (!plugin.getConfig().getBoolean("icons.enabled", false)) return;
        if (icons.isEmpty()) refreshIcons();
        if (icons.isEmpty()) return;
        int interval = Math.max(5, plugin.getConfig().getInt("icons.rotation-seconds", 60));
        int index = (int) Math.floorMod(Instant.now().getEpochSecond() / interval, icons.size());
        try {
            event.setServerIcon(Bukkit.loadServerIcon(icons.get(index)));
        } catch (Exception exception) {
            plugin.getLogger().warning("No se pudo cargar el icono MOTD " + icons.get(index).getName() + ": " + exception.getMessage());
        }
    }
}
