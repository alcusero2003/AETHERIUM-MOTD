package com.aetherium.motd;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class MotdCommand implements CommandExecutor, TabCompleter {
    private final JavaPlugin plugin;
    private final MotdManager manager;

    public MotdCommand(JavaPlugin plugin, MotdManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String requiredPermission = args.length > 0 && args[0].equalsIgnoreCase("reload")
                ? "aetherium.motd.reload"
                : args.length > 0 && args[0].equalsIgnoreCase("preview")
                ? "aetherium.motd.preview"
                : "aetherium.motd.admin";
        if (!sender.hasPermission(requiredPermission)) {
            sender.sendMessage(Component.text("No tienes permiso para ejecutar este comando.", NamedTextColor.RED));
            return true;
        }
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
                sender.sendMessage(Component.text("AETHERIUM-MOTD 0.4.0", NamedTextColor.GOLD));
                sender.sendMessage(Component.text("Perfil: " + manager.getActiveProfile(), NamedTextColor.GRAY));
                sender.sendMessage(Component.text("Estado: " + (manager.isEnabled() ? "activado" : "desactivado"),
                        manager.isEnabled() ? NamedTextColor.GREEN : NamedTextColor.RED));
                sender.sendMessage(Component.text("Líneas configuradas: " + manager.getLines().size(), NamedTextColor.GRAY));
                sender.sendMessage(Component.text("Perfiles disponibles: " + manager.getAvailableProfiles().size(), NamedTextColor.GRAY));
            }
            default -> sendHelp(sender);
        }
        return true;
    }

    private void handleProfile(CommandSender sender, String[] args) {
        if (args.length == 2 && manager.selectProfile(args[1])) {
            sender.sendMessage(Component.text("Perfil MOTD cambiado a: " + manager.getActiveProfile(), NamedTextColor.GREEN));
            return;
        }
        if (args.length == 3 && args[1].equalsIgnoreCase("create")) {
            if (manager.createProfile(args[2])) {
                sender.sendMessage(Component.text("Perfil '" + args[2] + "' creado copiando el perfil activo.", NamedTextColor.GREEN));
            } else {
                sender.sendMessage(Component.text("No se pudo crear. Usa un nombre válido y comprueba que no exista.", NamedTextColor.RED));
            }
            return;
        }
        if (args.length == 3 && args[1].equalsIgnoreCase("delete")) {
            if (manager.deleteProfile(args[2])) {
                sender.sendMessage(Component.text("Perfil '" + args[2] + "' eliminado.", NamedTextColor.GREEN));
            } else {
                sender.sendMessage(Component.text("No se pudo eliminar. No puedes borrar 'celestial' ni el perfil activo; cambia de perfil primero.", NamedTextColor.RED));
            }
            return;
        }
        sender.sendMessage(Component.text("Uso: /amotd profile <nombre|create|delete> [nombre]", NamedTextColor.YELLOW));
    }

    private void handleLine(CommandSender sender, String[] args) {
        if (args.length >= 4 && args[1].equalsIgnoreCase("set")) {
            try {
                int number = Integer.parseInt(args[2]);
                if (manager.setLine(number, joinFrom(args, 3))) {
                    sender.sendMessage(Component.text("Línea " + number + " actualizada en '" + manager.getActiveProfile() + "'.", NamedTextColor.GREEN));
                } else {
                    sender.sendMessage(Component.text("No se pudo editar. Comprueba el número de línea y el texto.", NamedTextColor.RED));
                }
            } catch (NumberFormatException exception) {
                sender.sendMessage(Component.text("El número de línea debe ser un entero.", NamedTextColor.RED));
            }
            return;
        }
        if (args.length >= 3 && args[1].equalsIgnoreCase("add")) {
            if (manager.addLine(joinFrom(args, 2))) {
                sender.sendMessage(Component.text("Nueva línea agregada al perfil '" + manager.getActiveProfile() + "'.", NamedTextColor.GREEN));
            } else {
                sender.sendMessage(Component.text("El texto de la línea no puede estar vacío.", NamedTextColor.RED));
            }
            return;
        }
        if (args.length == 3 && args[1].equalsIgnoreCase("remove")) {
            try {
                int number = Integer.parseInt(args[2]);
                if (manager.removeLine(number)) {
                    sender.sendMessage(Component.text("Línea " + number + " eliminada.", NamedTextColor.GREEN));
                } else {
                    sender.sendMessage(Component.text("No existe esa línea.", NamedTextColor.RED));
                }
            } catch (NumberFormatException exception) {
                sender.sendMessage(Component.text("El número de línea debe ser un entero.", NamedTextColor.RED));
            }
            return;
        }
        sender.sendMessage(Component.text("Uso: /amotd line <set <n> <texto...>|add <texto...>|remove <n>", NamedTextColor.YELLOW));
    }

    private void handleTemplate(CommandSender sender, String[] args) {
        if (args.length >= 4 && args[1].equalsIgnoreCase("set")) {
            if (manager.setTemplate(args[2], joinFrom(args, 3), false)) {
                sender.sendMessage(Component.text("Plantilla global '" + args[2] + "' guardada.", NamedTextColor.GREEN));
            } else {
                sender.sendMessage(Component.text("Nombre o contenido de plantilla inválido.", NamedTextColor.RED));
            }
            return;
        }
        if (args.length >= 4 && args[1].equalsIgnoreCase("set-profile")) {
            if (manager.setTemplate(args[2], joinFrom(args, 3), true)) {
                sender.sendMessage(Component.text("Plantilla '" + args[2] + "' guardada para el perfil '" + manager.getActiveProfile() + "'.", NamedTextColor.GREEN));
            } else {
                sender.sendMessage(Component.text("Nombre o contenido de plantilla inválido.", NamedTextColor.RED));
            }
            return;
        }
        if (args.length == 3 && args[1].equalsIgnoreCase("delete")) {
            if (manager.deleteTemplate(args[2], false)) {
                sender.sendMessage(Component.text("Plantilla global '" + args[2] + "' eliminada.", NamedTextColor.GREEN));
            } else {
                sender.sendMessage(Component.text("No se encontró esa plantilla global.", NamedTextColor.RED));
            }
            return;
        }
        if (args.length == 3 && args[1].equalsIgnoreCase("delete-profile")) {
            if (manager.deleteTemplate(args[2], true)) {
                sender.sendMessage(Component.text("Plantilla local '" + args[2] + "' eliminada del perfil activo.", NamedTextColor.GREEN));
            } else {
                sender.sendMessage(Component.text("No se encontró esa plantilla local.", NamedTextColor.RED));
            }
            return;
        }
        sender.sendMessage(Component.text("Uso: /amotd template <set|set-profile|delete|delete-profile> <nombre> <MiniMessage...>", NamedTextColor.YELLOW));
    }

    private String joinFrom(String[] args, int start) {
        return String.join(" ", Arrays.copyOfRange(args, start, args.length));
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(Component.text("༺ AETHERIUM-MOTD 0.4.0 ༻", NamedTextColor.GOLD));
        sender.sendMessage(Component.text("/amotd profiles — listar perfiles", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("/amotd profile <nombre> — cambiar perfil", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("/amotd profile create <nombre> — crear copia", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("/amotd profile delete <nombre> — eliminar perfil no activo", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("/amotd line set <n> <texto...> — editar línea", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("/amotd line add <texto...> — agregar línea", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("/amotd line remove <n> — eliminar línea", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("/amotd template set <nombre> <MiniMessage...> — plantilla global", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("/amotd template set-profile <nombre> <MiniMessage...> — plantilla del perfil", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("/amotd template delete <nombre> — eliminar plantilla global", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("/amotd template delete-profile <nombre> — eliminar plantilla del perfil", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("/amotd preview — previsualizar", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("/amotd reload — recargar config.yml", NamedTextColor.YELLOW));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> commands = new ArrayList<>();
            if (sender.hasPermission("aetherium.motd.admin")) {
                commands.addAll(List.of("help", "profiles", "profile", "line", "template", "info"));
            }
            if (sender.hasPermission("aetherium.motd.preview")) commands.add("preview");
            if (sender.hasPermission("aetherium.motd.reload")) commands.add("reload");
            return filter(commands, args[0]);
        }
        if (!sender.hasPermission("aetherium.motd.admin")) return List.of();
        if (args.length == 2 && args[0].equalsIgnoreCase("profile")) {
            List<String> choices = new ArrayList<>(manager.getAvailableProfiles());
            choices.add("create");
            choices.add("delete");
            return filter(choices, args[1]);
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("profile") && args[1].equalsIgnoreCase("delete")) {
            return filter(new ArrayList<>(manager.getAvailableProfiles()), args[2]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("line")) {
            return filter(List.of("set", "add", "remove"), args[1]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("template")) {
            return filter(List.of("set", "set-profile", "delete", "delete-profile"), args[1]);
        }
        return List.of();
    }

    private List<String> filter(List<String> choices, String prefix) {
        String normalized = prefix.toLowerCase(Locale.ROOT);
        return choices.stream()
                .filter(choice -> choice.toLowerCase(Locale.ROOT).startsWith(normalized))
                .toList();
    }
}
