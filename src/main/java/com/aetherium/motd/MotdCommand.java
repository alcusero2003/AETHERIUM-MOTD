package com.aetherium.motd;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.time.OffsetDateTime;

public final class MotdCommand implements CommandExecutor, TabCompleter {
    private final JavaPlugin plugin;
    private final MotdManager manager;
    private final MotdFeatureManager features;
    private final MotdBackupManager backups;
    private final MotdProfileIO profileIO;
    private final MotdAdminMenu adminMenu;

    public MotdCommand(JavaPlugin plugin, MotdManager manager, MotdFeatureManager features, MotdBackupManager backups, MotdAdminMenu adminMenu) {
        this.plugin = plugin;
        this.manager = manager;
        this.features = features;
        this.backups = backups;
        this.profileIO = new MotdProfileIO(plugin);
        this.adminMenu = adminMenu;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String requiredPermission = args.length > 0 && args[0].equalsIgnoreCase("reload")
                ? "aetherium.motd.reload"
                : args.length > 0 && args[0].equalsIgnoreCase("preview")
                ? "aetherium.motd.preview" : "aetherium.motd.admin";
        if (!sender.hasPermission(requiredPermission)) {
            sender.sendMessage(Component.text("No tienes permiso para ejecutar este comando.", NamedTextColor.RED));
            return true;
        }
        audit(sender, args);
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "profile" -> handleProfile(sender, args);
            case "profiles" -> {
                sender.sendMessage(Component.text("Perfiles disponibles: " + String.join(", ", manager.getAvailableProfiles()), NamedTextColor.GOLD));
                sender.sendMessage(Component.text("Perfil activo: " + manager.getActiveProfile(), NamedTextColor.GRAY));
            }
            case "line" -> handleLine(sender, args);
            case "template" -> handleTemplate(sender, args);
            case "maintenance" -> handleMaintenance(sender, args);
            case "effect" -> handleEffect(sender, args);
            case "event" -> handleEvent(sender, args);
            case "backup" -> handleBackup(sender, args);
            case "stats" -> handleStats(sender);
            case "modules" -> handleModules(sender);
            case "rotation" -> handleRotation(sender, args);
            case "gui" -> adminMenu.open(sender);
            case "reload" -> {
                if (!sender.hasPermission("aetherium.motd.reload")) {
                    sender.sendMessage(Component.text("No tienes permiso para recargar el MOTD.", NamedTextColor.RED));
                    return true;
                }
                plugin.reloadConfig();
                manager.reload();
                sender.sendMessage(Component.text("AETHERIUM-MOTD recargado. Perfil activo: " + manager.getActiveProfile(), NamedTextColor.GREEN));
            }
            case "preview" -> {
                if (!sender.hasPermission("aetherium.motd.preview")) {
                    sender.sendMessage(Component.text("No tienes permiso para previsualizar el MOTD.", NamedTextColor.RED));
                    return true;
                }
                sender.sendMessage(Component.text("Vista previa · " + manager.getActiveProfile(), NamedTextColor.GOLD));
                manager.getComponents().forEach(sender::sendMessage);
            }
            case "info" -> {
                sender.sendMessage(Component.text("AETHERIUM-MOTD 0.6.0", NamedTextColor.GOLD));
                sender.sendMessage(Component.text("Perfil: " + manager.getActiveProfile(), NamedTextColor.GRAY));
                sender.sendMessage(Component.text("Estado: " + (manager.isEnabled() ? "activado" : "desactivado"),
                        manager.isEnabled() ? NamedTextColor.GREEN : NamedTextColor.RED));
                sender.sendMessage(Component.text("Líneas configuradas: " + manager.getLines().size(), NamedTextColor.GRAY));
                sender.sendMessage(Component.text("Perfiles disponibles: " + manager.getAvailableProfiles().size(), NamedTextColor.GRAY));
                sender.sendMessage(Component.text("Rotación: " + (plugin.getConfig().getBoolean("rotation.enabled") ? "activada" : "desactivada") + " · " + plugin.getConfig().getString("rotation.mode", "sequential"), NamedTextColor.GRAY));
                sender.sendMessage(Component.text("Mantenimiento: " + (plugin.getConfig().getBoolean("maintenance.enabled") ? "activado" : "desactivado"), NamedTextColor.GRAY));
            }
            default -> sendHelp(sender);
        }
        return true;
    }

    private void audit(CommandSender sender, String[] args) {
        File folder = new File(plugin.getDataFolder(), "logs");
        if (!folder.exists() && !folder.mkdirs()) return;
        File log = new File(folder, "admin.log");
        String entry = OffsetDateTime.now() + " | " + sender.getName() + " | /amotd "
                + String.join(" ", args) + System.lineSeparator();
        try {
            Files.writeString(log.toPath(), entry, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException exception) {
            plugin.getLogger().warning("No se pudo guardar el historial administrativo: " + exception.getMessage());
        }
    }

    private void handleMaintenance(CommandSender sender, String[] args) {
        if (args.length < 2 || !(args[1].equalsIgnoreCase("on") || args[1].equalsIgnoreCase("off"))) {
            sender.sendMessage(Component.text("Uso: /amotd maintenance <on|off> [motivo] [fecha-ISO-8601]", NamedTextColor.YELLOW));
            return;
        }
        boolean enabled = args[1].equalsIgnoreCase("on");
        plugin.getConfig().set("maintenance.enabled", enabled);
        if (enabled && args.length >= 3) {
            String detail = joinFrom(args, 2);
            String[] parts = detail.split(" ");
            if (parts.length > 1 && parts[parts.length - 1].matches("\\d{4}-\\d{2}-\\d{2}T.*")) {
                String eta = parts[parts.length - 1];
                try { java.time.OffsetDateTime.parse(eta); plugin.getConfig().set("maintenance.estimated-end", eta); detail = String.join(" ", java.util.Arrays.copyOf(parts, parts.length - 1)); }
                catch (java.time.format.DateTimeParseException ignored) { }
            }
            plugin.getConfig().set("maintenance.reason", detail);
            plugin.getConfig().set("maintenance.motd", "<red>✦ AETHERIUM · MANTENIMIENTO ✦</red>" + "\n"
                    + "<gray>%maintenance_reason%</gray>" + "\n"
                    + "<gray>Estimación: %maintenance_eta%</gray>");
        }
        plugin.saveConfig();
        sender.sendMessage(Component.text("Modo mantenimiento " + (enabled ? "activado." : "desactivado."), NamedTextColor.GREEN));
    }

    private void handleEffect(CommandSender sender, String[] args) {
        if (args.length != 2) {
            sender.sendMessage(Component.text("Uso: /amotd effect <celestial|demonic|astral|aurora|imperial|none>", NamedTextColor.YELLOW));
            return;
        }
        String effect = args[1].toLowerCase(Locale.ROOT);
        if (!List.of("celestial", "demonic", "astral", "aurora", "imperial", "none").contains(effect)) {
            sender.sendMessage(Component.text("Efecto desconocido.", NamedTextColor.RED));
            return;
        }
        plugin.getConfig().set("effects.enabled", !effect.equals("none"));
        plugin.getConfig().set("effects.mode", effect);
        plugin.saveConfig();
        sender.sendMessage(Component.text("Efecto MOTD establecido: " + effect, NamedTextColor.GREEN));
    }

    private void handleEvent(CommandSender sender, String[] args) {
        if (args.length == 2 && args[1].equalsIgnoreCase("clear")) {
            plugin.getConfig().set("event.enabled", false);
            plugin.saveConfig();
            sender.sendMessage(Component.text("Evento y cuenta regresiva desactivados.", NamedTextColor.GREEN));
            return;
        }
        if (args.length == 3 && args[1].equalsIgnoreCase("design")) {
            String design = args[2];
            if (plugin.getConfig().getConfigurationSection("designs." + design) == null) {
                sender.sendMessage(Component.text("No existe el diseño '" + design + "'.", NamedTextColor.RED));
                return;
            }
            plugin.getConfig().set("event.design", design);
            plugin.saveConfig();
            sender.sendMessage(Component.text("Diseño especial de evento: " + design, NamedTextColor.GREEN));
            return;
        }
        if (args.length >= 4 && args[1].equalsIgnoreCase("set")) {
            String name = args[2];
            String date = args[3];
            try {
                java.time.OffsetDateTime start = java.time.OffsetDateTime.parse(date);
                java.time.OffsetDateTime end = args.length >= 5
                        ? java.time.OffsetDateTime.parse(args[4])
                        : start.plusHours(Math.max(1L, plugin.getConfig().getLong("event.duration-hours", 6L)));
                if (!end.isAfter(start)) throw new java.time.format.DateTimeParseException("La fecha final debe ser posterior al inicio.", args.length >= 5 ? args[4] : date, 0);
                plugin.getConfig().set("event.enabled", true);
                plugin.getConfig().set("event.name", name);
                plugin.getConfig().set("event.starts-at", start.toString());
                plugin.getConfig().set("event.ends-at", end.toString());
                plugin.saveConfig();
                sender.sendMessage(Component.text("Evento configurado: " + name + " · " + start + " → " + end, NamedTextColor.GREEN));
            } catch (java.time.format.DateTimeParseException exception) {
                sender.sendMessage(Component.text("Fecha inválida. Usa ISO-8601 con zona; puedes indicar inicio y fin. Ejemplo: 2027-01-01T20:00:00-03:00.", NamedTextColor.RED));
            }
            return;
        }
        sender.sendMessage(Component.text("Uso: /amotd event set <nombre> <fecha-ISO-8601> | /amotd event clear", NamedTextColor.YELLOW));
    }

    private void handleStats(CommandSender sender) {
        MotdRuntimeStatus status = new MotdRuntimeStatus();
        sender.sendMessage(Component.text("AETHERIUM · Estado del servidor", NamedTextColor.GOLD));
        for (String key : List.of("online", "max_players", "world_count", "tps", "tps_5m", "tps_15m", "uptime", "ram_used", "ram_max", "worlds_players")) {
            sender.sendMessage(Component.text(key + ": " + status.placeholder(key), NamedTextColor.GRAY));
        }
    }

    private void handleModules(CommandSender sender) {
        MotdRuntimeStatus status = new MotdRuntimeStatus();
        sender.sendMessage(Component.text("Módulos opcionales AETHERIUM", NamedTextColor.GOLD));
        for (String[] module : List.of(
                new String[]{"CORE", "AetheriumCore", "AETHERIUM-CORE"},
                new String[]{"WORLDS", "AETHERIUM-WORLDS", "AetheriumWorlds"},
                new String[]{"CHARACTERS", "AETHERIUM-CHARACTERS", "AetheriumCharacters"},
                new String[]{"DIVINIDADES", "AETHERIUM-DIVINIDADES", "AetheriumDivinidades"})) {
            boolean active = status.isEnabled(java.util.Arrays.copyOfRange(module, 1, module.length));
            sender.sendMessage(Component.text(module[0] + ": " + (active ? "detectado" : "no instalado"), active ? NamedTextColor.GREEN : NamedTextColor.GRAY));
        }
        sender.sendMessage(Component.text("La ausencia de un módulo no afecta al funcionamiento del MOTD.", NamedTextColor.GRAY));
    }

    private void handleRotation(CommandSender sender, String[] args) {
        if (args.length == 3 && args[1].equalsIgnoreCase("mode")
                && List.of("sequential", "random").contains(args[2].toLowerCase(Locale.ROOT))) {
            plugin.getConfig().set("rotation.mode", args[2].toLowerCase(Locale.ROOT));
            plugin.getConfig().set("rotation.enabled", true);
            plugin.saveConfig();
            sender.sendMessage(Component.text("Rotación activada en modo " + args[2].toLowerCase(Locale.ROOT) + ".", NamedTextColor.GREEN));
            return;
        }
        sender.sendMessage(Component.text("Uso: /amotd rotation mode <sequential|random>. Los horarios se configuran en rotation.schedule.", NamedTextColor.YELLOW));
    }

    private void handleBackup(CommandSender sender, String[] args) {
        if (args.length == 2 && args[1].equalsIgnoreCase("create")) {
            Optional<File> result = backups.createBackup();
            sender.sendMessage(result.map(file -> Component.text("Backup creado: " + file.getName(), NamedTextColor.GREEN))
                    .orElseGet(() -> Component.text("No se pudo crear el backup.", NamedTextColor.RED)));
            return;
        }
        if (args.length == 2 && args[1].equalsIgnoreCase("restore")) {
            Optional<File> result = backups.restoreLatest();
            if (result.isPresent()) {
                manager.reload();
                sender.sendMessage(Component.text("Backup restaurado: " + result.get().getName(), NamedTextColor.GREEN));
            } else {
                sender.sendMessage(Component.text("No hay backups disponibles o no se pudo restaurar.", NamedTextColor.RED));
            }
            return;
        }
        sender.sendMessage(Component.text("Uso: /amotd backup <create|restore>", NamedTextColor.YELLOW));
    }

    private void handleProfile(CommandSender sender, String[] args) {
        if (args.length == 2 && manager.selectProfile(args[1])) {
            sender.sendMessage(Component.text("Perfil MOTD cambiado a: " + manager.getActiveProfile(), NamedTextColor.GREEN));
            return;
        }
        if (args.length == 3 && args[1].equalsIgnoreCase("create")) {
            if (manager.createProfile(args[2])) sender.sendMessage(Component.text("Perfil '" + args[2] + "' creado copiando el perfil activo.", NamedTextColor.GREEN));
            else sender.sendMessage(Component.text("No se pudo crear. Usa un nombre válido y comprueba que no exista.", NamedTextColor.RED));
            return;
        }
        if (args.length == 3 && args[1].equalsIgnoreCase("export")) {
            try { sender.sendMessage(Component.text("Perfil exportado: " + profileIO.exportProfile(args[2]).getPath(), NamedTextColor.GREEN)); }
            catch (Exception exception) { sender.sendMessage(Component.text("No se pudo exportar: " + exception.getMessage(), NamedTextColor.RED)); }
            return;
        }
        if (args.length == 3 && args[1].equalsIgnoreCase("import")) {
            try { if (profileIO.importProfile(args[2])) { manager.reload(); sender.sendMessage(Component.text("Perfil importado: " + args[2], NamedTextColor.GREEN)); } else sender.sendMessage(Component.text("Archivo de perfil inválido o inexistente.", NamedTextColor.RED)); }
            catch (Exception exception) { sender.sendMessage(Component.text("No se pudo importar: " + exception.getMessage(), NamedTextColor.RED)); }
            return;
        }
        if (args.length == 3 && args[1].equalsIgnoreCase("delete")) {
            if (manager.deleteProfile(args[2])) sender.sendMessage(Component.text("Perfil '" + args[2] + "' eliminado.", NamedTextColor.GREEN));
            else sender.sendMessage(Component.text("No se pudo eliminar. No puedes borrar 'celestial' ni el perfil activo; cambia de perfil primero.", NamedTextColor.RED));
            return;
        }
        sender.sendMessage(Component.text("Uso: /amotd profile <nombre|create|delete> [nombre]", NamedTextColor.YELLOW));
    }

    private void handleLine(CommandSender sender, String[] args) {
        if (args.length >= 4 && args[1].equalsIgnoreCase("set")) {
            try {
                int number = Integer.parseInt(args[2]);
                if (manager.setLine(number, joinFrom(args, 3))) sender.sendMessage(Component.text("Línea " + number + " actualizada en '" + manager.getActiveProfile() + "'.", NamedTextColor.GREEN));
                else sender.sendMessage(Component.text("No se pudo editar. Comprueba el número de línea y el texto.", NamedTextColor.RED));
            } catch (NumberFormatException exception) {
                sender.sendMessage(Component.text("El número de línea debe ser un entero.", NamedTextColor.RED));
            }
            return;
        }
        if (args.length >= 3 && args[1].equalsIgnoreCase("add")) {
            if (manager.addLine(joinFrom(args, 2))) sender.sendMessage(Component.text("Nueva línea agregada al perfil '" + manager.getActiveProfile() + "'.", NamedTextColor.GREEN));
            else sender.sendMessage(Component.text("El texto de la línea no puede estar vacío.", NamedTextColor.RED));
            return;
        }
        if (args.length == 3 && args[1].equalsIgnoreCase("remove")) {
            try {
                int number = Integer.parseInt(args[2]);
                if (manager.removeLine(number)) sender.sendMessage(Component.text("Línea " + number + " eliminada.", NamedTextColor.GREEN));
                else sender.sendMessage(Component.text("No existe esa línea.", NamedTextColor.RED));
            } catch (NumberFormatException exception) {
                sender.sendMessage(Component.text("El número de línea debe ser un entero.", NamedTextColor.RED));
            }
            return;
        }
        sender.sendMessage(Component.text("Uso: /amotd line <set <n> <texto...>|add <texto...>|remove <n>", NamedTextColor.YELLOW));
    }

    private void handleTemplate(CommandSender sender, String[] args) {
        if (args.length >= 4 && args[1].equalsIgnoreCase("set")) {
            if (manager.setTemplate(args[2], joinFrom(args, 3), false)) sender.sendMessage(Component.text("Plantilla global '" + args[2] + "' guardada.", NamedTextColor.GREEN));
            else sender.sendMessage(Component.text("Nombre o contenido de plantilla inválido.", NamedTextColor.RED));
            return;
        }
        if (args.length >= 4 && args[1].equalsIgnoreCase("set-profile")) {
            if (manager.setTemplate(args[2], joinFrom(args, 3), true)) sender.sendMessage(Component.text("Plantilla '" + args[2] + "' guardada para el perfil '" + manager.getActiveProfile() + "'.", NamedTextColor.GREEN));
            else sender.sendMessage(Component.text("Nombre o contenido de plantilla inválido.", NamedTextColor.RED));
            return;
        }
        if (args.length == 3 && args[1].equalsIgnoreCase("delete")) {
            if (manager.deleteTemplate(args[2], false)) sender.sendMessage(Component.text("Plantilla global '" + args[2] + "' eliminada.", NamedTextColor.GREEN));
            else sender.sendMessage(Component.text("No se encontró esa plantilla global.", NamedTextColor.RED));
            return;
        }
        if (args.length == 3 && args[1].equalsIgnoreCase("delete-profile")) {
            if (manager.deleteTemplate(args[2], true)) sender.sendMessage(Component.text("Plantilla local '" + args[2] + "' eliminada del perfil activo.", NamedTextColor.GREEN));
            else sender.sendMessage(Component.text("No se encontró esa plantilla local.", NamedTextColor.RED));
            return;
        }
        sender.sendMessage(Component.text("Uso: /amotd template <set|set-profile|delete|delete-profile> <nombre> <MiniMessage...>", NamedTextColor.YELLOW));
    }

    private String joinFrom(String[] args, int start) {
        return String.join(" ", Arrays.copyOfRange(args, start, args.length));
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(Component.text("༺ AETHERIUM-MOTD 0.6.0 ༻", NamedTextColor.GOLD));
        for (String line : List.of(
                "/amotd profiles · listar perfiles", "/amotd profile <nombre> · cambiar perfil",
                "/amotd profile create|delete|export|import <nombre> · gestionar perfiles", "/amotd line set|add|remove · editar líneas",
                "/amotd template set|set-profile|delete|delete-profile · plantillas",
                "/amotd maintenance <on|off> [motivo] [fecha-ISO] · mantenimiento",
                "/amotd effect <celestial|demonic|astral|aurora|imperial|none> · efecto",
                "/amotd event set <nombre> <inicio-ISO> [fin-ISO] | design <id> | clear · eventos",
                "/amotd backup <create|restore> · copias de config", "/amotd profile export|import <nombre> · compartir perfiles",
                "/amotd rotation mode <sequential|random> · selección de diseños",
                "/amotd stats · métricas del servidor", "/amotd modules · módulos AETHERIUM detectados", "/amotd gui · panel visual", "/amotd preview · vista previa",
                "/amotd reload · recargar", "/amotd info · estado")) {
            sender.sendMessage(Component.text(line, NamedTextColor.YELLOW));
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> choices = new ArrayList<>();
            if (sender.hasPermission("aetherium.motd.admin")) choices.addAll(List.of("help", "profiles", "profile", "line", "template", "info", "maintenance", "effect", "event", "backup", "stats", "modules", "rotation", "gui"));
            if (sender.hasPermission("aetherium.motd.preview")) choices.add("preview");
            if (sender.hasPermission("aetherium.motd.reload")) choices.add("reload");
            return filter(choices, args[0]);
        }
        if (!sender.hasPermission("aetherium.motd.admin")) return List.of();
        if (args.length == 2 && args[0].equalsIgnoreCase("profile")) {
            List<String> choices = new ArrayList<>(manager.getAvailableProfiles());
            choices.addAll(List.of("create", "delete", "export", "import"));
            return filter(choices, args[1]);
        }
        if (args.length == 2) {
            return switch (args[0].toLowerCase(Locale.ROOT)) {
                case "line" -> filter(List.of("set", "add", "remove"), args[1]);
                case "template" -> filter(List.of("set", "set-profile", "delete", "delete-profile"), args[1]);
                case "maintenance" -> filter(List.of("on", "off"), args[1]);
                case "effect" -> filter(List.of("celestial", "demonic", "astral", "aurora", "imperial", "none"), args[1]);
                case "event" -> filter(List.of("set", "clear", "design"), args[1]);
                case "backup" -> filter(List.of("create", "restore"), args[1]);
                case "rotation" -> filter(List.of("mode"), args[1]);
                default -> List.of();
            };
        }
        return List.of();
    }

    private List<String> filter(List<String> choices, String prefix) {
        String normalized = prefix.toLowerCase(Locale.ROOT);
        return choices.stream().filter(choice -> choice.toLowerCase(Locale.ROOT).startsWith(normalized)).toList();
    }
}
