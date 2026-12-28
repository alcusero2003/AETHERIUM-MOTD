package com.aetherium.motd;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.server.ServerListPingEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.time.Duration;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Optional MOTD runtime layer. Legacy profiles remain the fallback. */
public final class MotdFeatureManager {
    private static final MiniMessage MINI = MiniMessage.miniMessage();
    private static final Pattern PLACEHOLDER = Pattern.compile("%([a-zA-Z0-9_]+)%");
    private final JavaPlugin plugin;
    private final MotdManager legacyManager;
    private final MotdRuntimeStatus runtimeStatus = new MotdRuntimeStatus();
    private List<File> icons = List.of();
    private long lastIconScanMillis;
    private int previousRandomIndex = -1;
    private long previousRandomBucket = Long.MIN_VALUE;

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

        String effect = plugin.getConfig().getString("effects.mode", "none");
        if (!plugin.getConfig().getBoolean("rotation.enabled", false)) {
            applyIcon(event);
            List<String> profileLines = withRotatingMessage(legacyManager.getLines());
            if (plugin.getConfig().getBoolean("effects.enabled", false)
                    && effect != null && !effect.equalsIgnoreCase("none")) {
                event.motd(renderLines(profileLines, effect));
                return true;
            }
            if (plugin.getConfig().getBoolean("messages.enabled", false)) {
                event.motd(renderLines(profileLines, "none"));
                return true;
            }
            return false;
        }

        String selected = selectDesign();
        if (selected == null || selected.isBlank()) {
            applyIcon(event);
            return false;
        }
        ConfigurationSection design = plugin.getConfig().getConfigurationSection("designs." + selected);
        if (design == null) {
            plugin.getLogger().warning("Diseño MOTD inexistente: " + selected);
            applyIcon(event);
            return false;
        }

        List<String> lines = withRotatingMessage(design.getStringList("lines"));
        String designEffect = design.getString("effect", effect);
        event.motd(renderLines(lines, designEffect));
        applyIcon(event);
        return true;
    }

    private String selectDesign() {
        if (plugin.getConfig().getBoolean("event.enabled", false)) {
            String eventDesign = plugin.getConfig().getString("event.design", "");
            if (!eventDesign.isBlank() && eventIsActive()) return eventDesign;
        }

        List<Map<?, ?>> schedule = plugin.getConfig().getMapList("rotation.schedule");
        if (!schedule.isEmpty()) {
            ZoneId zone;
            try {
                zone = ZoneId.of(plugin.getConfig().getString("rotation.timezone", ZoneId.systemDefault().getId()));
            } catch (DateTimeException exception) {
                plugin.getLogger().warning("Zona horaria inválida en rotation.timezone; se usará la zona local.");
                zone = ZoneId.systemDefault();
            }
            java.time.ZonedDateTime now = java.time.ZonedDateTime.now(zone);
            String today = now.getDayOfWeek().name().toLowerCase(Locale.ROOT);
            LocalTime time = now.toLocalTime();
            for (Map<?, ?> slot : schedule) {
                Object daysValue = slot.get("days");
                boolean dayMatches = daysValue == null || daysValue.toString().equalsIgnoreCase("all")
                        || daysValue.toString().toLowerCase(Locale.ROOT).contains(today);
                String start = String.valueOf(slot.containsKey("start") ? slot.get("start") : "00:00");
                String end = String.valueOf(slot.containsKey("end") ? slot.get("end") : "23:59");
                try {
                    LocalTime from = LocalTime.parse(start);
                    LocalTime to = LocalTime.parse(end);
                    boolean timeMatches = from.equals(to) || (from.isBefore(to)
                            ? !time.isBefore(from) && time.isBefore(to)
                            : !time.isBefore(from) || time.isBefore(to));
                    Object design = slot.get("design");
                    if (dayMatches && timeMatches && design instanceof String designId && !designId.isBlank()) return designId;
                } catch (RuntimeException exception) {
                    plugin.getLogger().warning("Horario MOTD inválido: " + slot);
                }
            }
        }

        List<String> designs = plugin.getConfig().getStringList("rotation.designs");
        if (designs.isEmpty()) return null;
        String mode = plugin.getConfig().getString("rotation.mode", "sequential");
        if ("random".equalsIgnoreCase(mode) && designs.size() > 1) {
            int interval = Math.max(5, plugin.getConfig().getInt("rotation.interval-seconds", 30));
            long bucket = Instant.now().getEpochSecond() / interval;
            if (bucket != previousRandomBucket) {
                int index;
                do {
                    index = java.util.concurrent.ThreadLocalRandom.current().nextInt(designs.size());
                } while (index == previousRandomIndex);
                previousRandomIndex = index;
                previousRandomBucket = bucket;
            }
            return designs.get(previousRandomIndex);
        }
        int interval = Math.max(5, plugin.getConfig().getInt("rotation.interval-seconds", 30));
        int index = (int) Math.floorMod(Instant.now().getEpochSecond() / interval, designs.size());
        return designs.get(index);
    }

    /**
     * Keeps the selected design/profile header and rotates only its second line.
     * This preserves the classic two-line Minecraft server-list layout.
     */
    private List<String> withRotatingMessage(List<String> baseLines) {
        if (!plugin.getConfig().getBoolean("messages.enabled", false)) return baseLines;
        List<String> messages = plugin.getConfig().getStringList("messages.entries");
        if (messages.isEmpty()) return baseLines;

        int interval = Math.max(5, plugin.getConfig().getInt("messages.interval-seconds", 45));
        long bucket = Instant.now().getEpochSecond() / interval;
        int index;
        String mode = plugin.getConfig().getString("messages.mode", "sequential");
        if ("random".equalsIgnoreCase(mode) && messages.size() > 1) {
            if (bucket != previousMessageBucket) {
                int next;
                do {
                    next = java.util.concurrent.ThreadLocalRandom.current().nextInt(messages.size());
                } while (next == previousMessageIndex);
                previousMessageIndex = next;
                previousMessageBucket = bucket;
            }
            index = previousMessageIndex < 0 ? 0 : previousMessageIndex;
        } else {
            index = (int) Math.floorMod(bucket, messages.size());
        }

        String message = messages.get(index);
        List<String> result = new ArrayList<>(baseLines);
        if (result.isEmpty()) result.add("");
        if (result.size() == 1) result.add(message);
        else result.set(1, message);
        if (result.size() > 2) result = new ArrayList<>(result.subList(0, 2));
        return List.copyOf(result);
    }

    private long previousMessageBucket = Long.MIN_VALUE;
    private int previousMessageIndex = -1;

    private boolean eventIsActive() {
        try {
            Instant start = OffsetDateTime.parse(plugin.getConfig().getString("event.starts-at", "")).toInstant();
            Instant end = OffsetDateTime.parse(plugin.getConfig().getString("event.ends-at", "")).toInstant();
            return !Instant.now().isBefore(start) && Instant.now().isBefore(end);
        } catch (RuntimeException ignored) {
            return false;
        }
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
            plugin.getLogger().warning("MiniMessage inválido en el MOTD; se muestra como texto plano.");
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
                case "event" -> plugin.getConfig().getString("event.name", "");
                case "countdown" -> countdown();
                case "server_status" -> plugin.getConfig().getBoolean("maintenance.enabled", false) ? "maintenance" : "online";
                case "maintenance_reason" -> plugin.getConfig().getString("maintenance.reason", "");
                case "maintenance_eta" -> maintenanceEta();
                default -> runtimeStatus.placeholder(key);
            };
            if (value == null) value = matcher.group();
            matcher.appendReplacement(result, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    private String maintenanceEta() {
        String target = plugin.getConfig().getString("maintenance.estimated-end", "");
        if (target == null || target.isBlank()) return "por anunciar";
        try {
            long seconds = Duration.between(Instant.now(), OffsetDateTime.parse(target).toInstant()).getSeconds();
            if (seconds <= 0) return "en breve";
            return TimeUnit.SECONDS.toHours(seconds) + "h " + (TimeUnit.SECONDS.toMinutes(seconds) % 60) + "m";
        } catch (DateTimeParseException exception) {
            return target;
        }
    }

    private String countdown() {
        if (!plugin.getConfig().getBoolean("event.enabled", false)) return "";
        try {
            Instant now = Instant.now();
            Instant start = OffsetDateTime.parse(plugin.getConfig().getString("event.starts-at", "")).toInstant();
            Instant end;
            String configuredEnd = plugin.getConfig().getString("event.ends-at", "");
            if (configuredEnd == null || configuredEnd.isBlank()) {
                long hours = Math.max(1L, plugin.getConfig().getLong("event.duration-hours", 6L));
                end = start.plus(Duration.ofHours(hours));
            } else {
                end = OffsetDateTime.parse(configuredEnd).toInstant();
            }

            if (now.isBefore(start)) {
                return "Comienza en " + formatCountdown(Duration.between(now, start).getSeconds());
            }
            if (now.isBefore(end)) {
                return "En curso · termina en " + formatCountdown(Duration.between(now, end).getSeconds());
            }
            return "Evento finalizado";
        } catch (DateTimeException exception) {
            return "fecha-invalida";
        }
    }

    private String formatCountdown(long seconds) {
        long remaining = Math.max(0L, seconds);
        long days = TimeUnit.SECONDS.toDays(remaining);
        long hours = TimeUnit.SECONDS.toHours(remaining) % 24;
        long minutes = TimeUnit.SECONDS.toMinutes(remaining) % 60;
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
        lastIconScanMillis = System.currentTimeMillis();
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
        if (files != null) for (File file : files) found.add(file);
        found.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
        icons = List.copyOf(found);
    }

    private void applyIcon(ServerListPingEvent event) {
        if (!plugin.getConfig().getBoolean("icons.enabled", false)) return;
        if (icons.isEmpty() || System.currentTimeMillis() - lastIconScanMillis >= 30_000L) refreshIcons();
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
