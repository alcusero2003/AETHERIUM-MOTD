package com.aetherium.motd;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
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
        if (!sender.hasPermission("aetherium.motd.admin")) {
            sender.sendMessage(Component.text("No tienes permiso para administrar AETHERIUM-MOTD.", NamedTextColor.RED));
            return true;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "profile" -> {
                if (args.length != 2) {
                    sender.sendMessage(Component.text("Uso: /aetheriummotd profile <nombre>", NamedTextColor.YELLOW));
                    return true;
                }
                if (!manager.selectProfile(args[1])) {
                    sender.sendMessage(Component.text("Perfil inexistente. Usa /aetheriummotd profiles para ver los disponibles.", NamedTextColor.RED));
                    return true;
                }
                sender.sendMessage(Component.text("Perfil MOTD cambiado a: " + manager.getActiveProfile(), NamedTextColor.GREEN));
            }
            case "profiles" -> {
                sender.sendMessage(Component.text("Perfiles disponibles: " + String.join(", ", manager.getAvailableProfiles()), NamedTextColor.GOLD));
                sender.sendMessage(Component.text("Perfil activo: " + manager.getActiveProfile(), NamedTextColor.GRAY));
            }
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
                sender.sendMessage(Component.text("AETHERIUM-MOTD 0.2.0", NamedTextColor.GOLD));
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

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(Component.text("༺ AETHERIUM-MOTD ༻", NamedTextColor.GOLD));
        sender.sendMessage(Component.text("/aetheriummotd profiles — listar perfiles", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("/aetheriummotd profile <nombre> — cambiar perfil", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("/aetheriummotd preview — previsualizar", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("/aetheriummotd reload — recargar config.yml", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("/aetheriummotd info — información", NamedTextColor.YELLOW));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("aetherium.motd.admin")) return List.of();
        if (args.length == 1) {
            return filter(List.of("help", "profiles", "profile", "preview", "reload", "info"), args[0]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("profile")) {
            return filter(new ArrayList<>(manager.getAvailableProfiles()), args[1]);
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
