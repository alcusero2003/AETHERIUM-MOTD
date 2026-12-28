package com.aetherium.motd;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.management.ManagementFactory;
import java.util.Locale;
import java.util.Map;
import java.util.StringJoiner;

/**
 * Runtime-only metrics and optional ecosystem discovery.
 * No compile-time dependency on CORE or any AETHERIUM module is required.
 */
public final class MotdRuntimeStatus {
    private final long startedAt = ManagementFactory.getRuntimeMXBean().getStartTime();

    public String placeholder(String key) {
        return switch (key.toLowerCase(Locale.ROOT)) {
            case "online" -> Integer.toString(Bukkit.getOnlinePlayers().size());
            case "max_players" -> Integer.toString(Bukkit.getMaxPlayers());
            case "world_count" -> Integer.toString(Bukkit.getWorlds().size());
            case "server_version" -> Bukkit.getMinecraftVersion();
            case "tps" -> String.format(Locale.ROOT, "%.1f", Math.min(20.0, Bukkit.getTPS()[0]));
            case "tps_5m" -> String.format(Locale.ROOT, "%.1f", Math.min(20.0, Bukkit.getTPS()[1]));
            case "tps_15m" -> String.format(Locale.ROOT, "%.1f", Math.min(20.0, Bukkit.getTPS()[2]));
            case "uptime" -> duration(System.currentTimeMillis() - startedAt);
            case "ram_used" -> memoryUsed();
            case "ram_max" -> memoryMax();
            case "server_status" -> "online";
            case "core_status" -> moduleStatus("AetheriumCore", "AETHERIUM-CORE", "Aetherium-Core");
            case "worlds_status" -> moduleStatus("AETHERIUM-WORLDS", "AetheriumWorlds", "Aetherium-WORLDS");
            case "characters_status" -> moduleStatus("AETHERIUM-CHARACTERS", "AetheriumCharacters", "Aetherium-Characters");
            case "divinidades_status" -> moduleStatus("AETHERIUM-DIVINIDADES", "AetheriumDivinidades", "AETHERIUM-DIVINIDADES-");
            case "worlds_list" -> worldsList();
            case "worlds_players" -> worldPlayers();
            case "modules_status" -> modulesStatus();
            default -> null;
        };
    }

    public boolean isEnabled(String... names) {
        for (String name : names) {
            Plugin plugin = Bukkit.getPluginManager().getPlugin(name);
            if (plugin != null && plugin.isEnabled()) return true;
        }
        return false;
    }

    private String moduleStatus(String... names) {
        return isEnabled(names) ? "online" : "offline";
    }

    private String modulesStatus() {
        return "CORE:" + moduleStatus("AetheriumCore", "AETHERIUM-CORE")
                + " WORLDS:" + moduleStatus("AETHERIUM-WORLDS", "AetheriumWorlds")
                + " CHARACTERS:" + moduleStatus("AETHERIUM-CHARACTERS", "AetheriumCharacters")
                + " DIVINIDADES:" + moduleStatus("AETHERIUM-DIVINIDADES", "AetheriumDivinidades");
    }

    private String worldsList() {
        StringJoiner joiner = new StringJoiner(", ");
        for (World world : Bukkit.getWorlds()) joiner.add(world.getName());
        return joiner.toString();
    }

    private String worldPlayers() {
        StringJoiner joiner = new StringJoiner(" | ");
        for (World world : Bukkit.getWorlds()) {
            long count = Bukkit.getOnlinePlayers().stream().filter(player -> player.getWorld().equals(world)).count();
            joiner.add(world.getName() + ":" + count);
        }
        return joiner.toString();
    }

    private String memoryUsed() {
        Runtime runtime = Runtime.getRuntime();
        return Long.toString((runtime.totalMemory() - runtime.freeMemory()) / 1024L / 1024L) + "MB";
    }

    private String memoryMax() {
        return Long.toString(Runtime.getRuntime().maxMemory() / 1024L / 1024L) + "MB";
    }

    private String duration(long millis) {
        long seconds = Math.max(0, millis) / 1000;
        long days = seconds / 86400;
        long hours = (seconds % 86400) / 3600;
        long minutes = (seconds % 3600) / 60;
        return days + "d " + hours + "h " + minutes + "m";
    }
}
